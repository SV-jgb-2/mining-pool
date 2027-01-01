package com.svalerojgb.miningpool.server;

import com.svalerojgb.miningpool.common.HasCalculator;
import com.svalerojgb.miningpool.common.Protocol;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

// Patrón observer: cuando cambia la dificultad o se resuelve un bloque,
// avisa automáticamente a todos los EchoThread conectados.
public class Chat {
    private final PropertyChangeSupport pcs = new PropertyChangeSupport(this);

    // CopyOnWriteArrayList es thread-safe y permite iterar sin ConcurrentModificationException
    private final CopyOnWriteArrayList<EchoThread> sessionsClients = new CopyOnWriteArrayList<>();

    // Estado del bloque
    private final BlockGenerator blockGenerator = new BlockGenerator();
    private final List<String> pendingTransactions = new ArrayList<>();
    private String currentBlock = null;
    private boolean blockSolved = false;
    private int difficulty = Protocol.DEFAULT_DIFFICULTY;
    private int nextRangeStart = 0;

    // --- OBSERVER ---

    public void addPropertyChangeListener(PropertyChangeListener listener) {
        this.pcs.addPropertyChangeListener(listener);
    }

    public void removePropertyChangeListener(PropertyChangeListener listener) {
        this.pcs.removePropertyChangeListener(listener);
    }

    private int getRangeSize() {
        // Mínimo 1000; para dificultades altas escalamos con (16^difficulty) * 2
        return Math.max(1000, (int) Math.pow(16, difficulty) * 2);
    }

    // --- CLIENTES ---

    public synchronized boolean addClient(EchoThread client) {
        // Operación atómica: evita duplicados si manda connect/S dos veces
        return sessionsClients.addIfAbsent(client);
    }

    public synchronized void assignIfActive(EchoThread client) {
        if (currentBlock == null || blockSolved) {
            // Si hay suficientes transacciones enviadas por clientes, priorizamos ese bloque
            if (pendingTransactions.size() >= Protocol.TRANS_FOR_BLOCK) {
                startNewBlock(consumePendingTransactions());
            } else {
                // Si aún no existe bloque o el anterior ya se resolvió, lanzamos uno nuevo AL INSTANTE
                startNewBlock();
            }
        } else {
            // Si ya hay un bloque activo sin resolver, le damos el siguiente rango libre
            assignRange(client);
        }
    }

    // --- TRANSACCIONES ENVIADAS POR CLIENTES ---

    private String consumePendingTransactions() {
        StringBuilder trama = new StringBuilder();
        for (int i = 0; i < Protocol.TRANS_FOR_BLOCK; i++) {
            trama.append(pendingTransactions.remove(0));
        }
        return trama.toString();
    }

    public synchronized void addTransaction(String tx, EchoThread sender) {
        pendingTransactions.add(tx);
        int count = pendingTransactions.size();
        System.out.println("[server:CH] Transacción recibida (" + count + "/"
                + Protocol.TRANS_FOR_BLOCK + "): " + tx);

        if (count >= Protocol.TRANS_FOR_BLOCK) {
            if (sessionsClients.isEmpty()) {
                sender.sendMessage("Transacción guardada (" + count + "/"
                        + Protocol.TRANS_FOR_BLOCK + "). Se minará cuando haya mineros conectados.");
                return;
            }
            String trama = consumePendingTransactions();
            sender.sendMessage("Se han agrupado " + Protocol.TRANS_FOR_BLOCK
                    + " transacciones. Lanzando nuevo bloque.");
            startNewBlock(trama);
        } else {
            sender.sendMessage("Transacción añadida (" + count + "/"
                    + Protocol.TRANS_FOR_BLOCK + "): " + tx);
        }
    }

    public synchronized void assignNextRangeIfActive(EchoThread client) {
        if (currentBlock != null && !blockSolved && sessionsClients.contains(client)) {
            assignRange(client);
        }
    }

    public synchronized boolean isClientActive(EchoThread client) {
        return sessionsClients.contains(client);
    }

    public void removeClient(EchoThread client) {
        sessionsClients.remove(client);
    }

    public int getClientCount() {
        return sessionsClients.size();
    }

    // DIFICULTAD //
    // Métodos de dificultad (única fuente de verdad + aviso por Observer):
    public synchronized int getDifficulty() {
        return difficulty;
    }

    public synchronized void setDifficulty(int newDifficulty) {
        this.difficulty = Math.max(1, Math.min(5, newDifficulty));
        this.currentBlock = null;
        this.blockSolved = false;
        this.sessionsClients.clear(); // esperan a reconfirmar [S/N] para entrar en la nueva ronda
        System.out.println("[server:CH] Dificultad establecida en " + this.difficulty + " ceros (esperando respuesta [S/N] de los clientes)");
        this.pcs.firePropertyChange("difficulty", null, Protocol.DIFFICULTY + " " + this.difficulty);
    }


    // --- CREADOR Y REPARTIDOR DE BLOQUES ---

    private synchronized void assignRange(EchoThread client) {
        int rangeSize = getRangeSize();
        int start = nextRangeStart;
        int end = start + rangeSize - 1;
        nextRangeStart += rangeSize;

        System.out.println("[server:CH] Enviando a " + client.getName() + " -> rango " + start + "-" + end);
        client.sendMessage(Protocol.NEW_REQUEST + " " + start + "-" + end + " " + currentBlock);
    }

    public synchronized void startNewBlock() {
        startNewBlock(String.valueOf(blockGenerator.plot()));
    }

    public synchronized void startNewBlock(String trama) {
        if (sessionsClients.isEmpty()) return;

        nextRangeStart = 0;
        currentBlock = trama;
        blockSolved = false;
        System.out.println("[server:CH] === NUEVO BLOQUE (dif=" + difficulty + ") === TRAMA: " + currentBlock);

        for (EchoThread client : sessionsClients) {
            assignRange(client);
        }
    }

    public synchronized boolean validationSolution(int salt, EchoThread winner) throws NoSuchAlgorithmException {
        if (currentBlock != null && !blockSolved && HasCalculator.validate(currentBlock, salt, difficulty)) {
            blockSolved = true;
            System.out.println("[server:CH] ✅ SOLUCIÓN VÁLIDA de " + winner.getName()
                    + " | Salt = " + salt
                    + " | Enviando END a todos");
            pcs.firePropertyChange("end", null, Protocol.END);
            return true;
        } else {
            System.out.println("[server:CH] ❌ Solución rechazada de " + winner.getName()
                    + " (inválida o bloque ya resuelto) | Salt = " + salt);
            return false;
        }
    }
}