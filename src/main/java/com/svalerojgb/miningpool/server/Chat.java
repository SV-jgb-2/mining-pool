package com.svalerojgb.miningpool.server;

import com.svalerojgb.miningpool.common.HasCalculator;
import com.svalerojgb.miningpool.common.Protocol;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

// Usamos patrón observer: Necesitamos que cuando `Chat` reciba un mensaje nuevo,
// avise automáticamente a todos los `EchoThread` conectados para que cada hilo se
// lo reenvíe a su cliente por su `PrintWriter`. chat = emisor
public class Chat {
    // Para solucionar las condiciones de carrera 8race Conditions) varios hilos pueden llamar al mismo milisegundo a chat.addMessage
    // usamos una lista sincronizada (Collections.synchronizedList)
    private final List<String> messages = Collections.synchronizedList(new ArrayList<>());
    private final PropertyChangeSupport pcs = new PropertyChangeSupport(this);

    // Sesión Cliente
    // CopyOnWriteArrayList es thread-safe y permite iterar sin ConcurrentModificationException
    // (ideal para listas de conexiones que se leen mucho y cambian poco).
    private  final CopyOnWriteArrayList<EchoThread> sessionsClients = new CopyOnWriteArrayList<>();

    // estado del bloque
    private String currentBlock = null;
    private boolean blockSolved = false;
    BlockGenerator blockGenerator;

    public Chat() {
        blockGenerator = new BlockGenerator();
    }

    // Para que un cliente no se quede esperando un nuevo bloque y pueda empezr aminar al conectarse
    private int nextRangeStart = 0;
    private static final int RANGE_SIZE = 1000;
    private synchronized void assignRange(EchoThread client) {
        int start = nextRangeStart;
        int end = start + RANGE_SIZE - 1;
        nextRangeStart += RANGE_SIZE;

        System.out.println("[server] Enviando a " + client.getName() + " -> rango " + start + "-" + end);
        client.sendMessage(Protocol.NEW_REQUEST + " " + start + "-" + end + " " + currentBlock);
    }

    public void addMessage(String msg) {
        // 1. Primero actualizamos el estado para que los listeners ya vean el mensaje guardado.
        // 2. Pasamos null como oldValue para forzar que el evento se dispare siempre
        //    (PropertyChangeSupport ignora el aviso si oldValue.equals(newValue), ej. dos "end" seguidos).
        messages.add(msg); // guardo msg
        this.pcs.firePropertyChange("messages", null, msg); // aviso del cambio
    }

    public List<String> getMessages() {
        return messages;
    }

    public void addPropertyChangeListener(PropertyChangeListener listener) {
        this.pcs.addPropertyChangeListener(listener);
    }

    public void removePropertyChangeListener(PropertyChangeListener listener) {
        this.pcs.removePropertyChangeListener(listener);
    }

    // CLIENTES

    public void addClient(EchoThread client) {
        // operación atómica: evista duplicados si manda connect dos veces
        boolean added = sessionsClients.addIfAbsent(client);
        if (added && currentBlock != null && !blockSolved) {
            assignRange(client);
        }
    }

    public void removeClient(EchoThread client) {
        sessionsClients.remove(client);
    }

    public int getClientCount() {
        return sessionsClients.size();
    }

    // CREADOR  Y REPATIDOR DE BLOQUES

    public synchronized void startNewBlock() {
        if (sessionsClients.isEmpty()) return;

        nextRangeStart = 0;
        currentBlock = String.valueOf(blockGenerator.plot());
        blockSolved = false;
        System.out.println("[server] === NUEVO BLOQUE === TRAMA: " + currentBlock);

        // enviamos a cada cliente su rango individual
        for (EchoThread client : sessionsClients) {
            assignRange(client);
        }
    }

    public synchronized boolean validationSolution(int salt, EchoThread winner) throws NoSuchAlgorithmException {
        var difficulty = 2;
        if (!blockSolved && HasCalculator.validate(currentBlock, salt, difficulty)) {
            blockSolved = true;
            System.out.println("[server] ✅ SOLUCIÓN VÁLIDA de " + winner.getName()
                    + " | Salt = " + salt
                    + " | Enviando END a todos");
            pcs.firePropertyChange("end", null, Protocol.END);
            return true;
        } else {
            System.out.println("[server] ❌ Solución rechazada de " + winner.getName()
                    + " (inválida o bloque ya resuelto) | Salt = " + salt);
            return false;
        }
    }
}
