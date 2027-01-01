package com.svalerojgb.miningpool.server;

import com.svalerojgb.miningpool.common.Protocol;

import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.security.NoSuchAlgorithmException;

public class EchoThread extends Thread implements PropertyChangeListener {
    private final Socket client;
    private final Chat chat;
    private BufferedReader in;
    private PrintWriter out;
    private volatile boolean running = true;  // garantiza visibilidad entre hilos
    private volatile boolean accepted = false; // true cuando el cliente acepta la negociación [S/N]
    public EchoThread(Socket client, Chat chat) { // recibe el socket del cliente para trabajar con él
        this.client = client;
        this.chat = chat;

        chat.addPropertyChangeListener(this);
    }

    @Override
    public void run() {
        try {
            // tengo conexión
            in = new BufferedReader(new InputStreamReader(client.getInputStream()));
            out = new PrintWriter(client.getOutputStream(), true);

            String msg;
            while (running && (msg = in.readLine()) != null) { // espera líneas de texto del cliente
                System.out.println("[client] " + msg);
                processMessage(msg.trim());
            }
        } catch (IOException e) {
            System.out.println("Cliente desconectado abruptamente: " + e.getMessage());
        } finally {
            // limpiamos estado y listeners ANTES de cerrar el socket
            chat.removeClient(this);
            chat.removePropertyChangeListener(this);
            System.out.println("Cliente eliminado. Total conectados: " + chat.getClientCount());
            try {
                if (!client.isClosed()) {
                    client.close();
                }
            } catch (IOException e) {
                System.err.println("Error cerrando socket: " + e.getMessage());
            }
        }
    }

    public void sendMessage(String msg) {
        if (out != null) {
            out.println(msg);
        }
    }

    private void sendCommandsHelp() {
        out.println("Comandos disponibles: tx|cantidad|origen|destino (ej: tx|50|a1|b2, se agrupan de "
                + Protocol.TRANS_FOR_BLOCK + " en " + Protocol.TRANS_FOR_BLOCK + "), "
                + Protocol.YES + "/" + Protocol.NO + " (negociación), "
                + Protocol.DISCONNECT + " (salir).");
    }

    // Implementación del protocolo con fase de negociación
    private void processMessage(String msg) {
        if (msg.equals(Protocol.CONNECT)) {
            // proponemos la dificultad REAL de chat (todavía NO entra al pool ni recibe new_request)
            int diff = chat.getDifficulty();
            out.println(Protocol.DIFFICULTY + " " + diff);
            out.println("La dificultad actual es " + diff
                    + " ceros. ¿Deseas iniciar el minado ahora o prefieres desconectarte? [S/N]:");

        } else if (msg.equalsIgnoreCase(Protocol.YES)) {
            // el cliente acepta la negociación (sincronizado con chat para evitar cruces con setDifficulty)
            synchronized (chat) {
                if (!accepted) {
                    accepted = true;
                    boolean added = chat.addClient(this);
                    String answer = Protocol.ACK + " - " + chat.getClientCount() + " Miner@/s conectad@/s";
                    System.out.println("[server:EC] " + answer);
                    out.println(answer);
                    out.println("¡Bienvenido! También puedes hacer tu propia transacción.");
                    sendCommandsHelp();
                    if (added) {
                        chat.assignIfActive(this);
                    }
                }
            }

        } else if (msg.equalsIgnoreCase(Protocol.NO)) {
            // el cliente rechaza y se desconecta limpiamente (ejecuta finally)
            out.println("Negociación rechazada. Bye!");
            running = false;

        } else if (msg.equals(Protocol.ACK)) {
            System.out.println("[server:EC] El cliente ha confirmado la petición");

        } else if (msg.equals(Protocol.NEXT_RANGE)) {
            if (!accepted) {
                return;
            }
            chat.assignNextRangeIfActive(this);

        } else if (msg.toLowerCase().startsWith(Protocol.TX + "|")) {
            if (!accepted || !chat.isClientActive(this)) {
                out.println("Error: debes aceptar la negociación [S/N] antes de enviar transacciones.");
                return;
            }
            String[] parts = msg.split("\\|");
            if (parts.length != 4 || parts[2].isBlank() || parts[3].isBlank()) {
                out.println("Error: formato inválido. Usa: tx|cantidad|origen|destino");
                return;
            }
            try {
                int amount = Integer.parseInt(parts[1].trim());
                if (amount <= 0) {
                    out.println("Error: la cantidad debe ser un entero positivo.");
                    return;
                }
                String tx = "mv|" + amount + "|" + parts[2].trim() + "|" + parts[3].trim() + ";";
                chat.addTransaction(tx, this);
            } catch (NumberFormatException e) {
                out.println("Error: la cantidad debe ser un número entero.");
            }

        } else if (msg.startsWith(Protocol.SOL + " ")) {
            if (!accepted || !chat.isClientActive(this)) {
                out.println("Error: debes aceptar la negociación [S/N] antes de minar.");
                return;
            }
            try {
                String[] parts = msg.split("\\s+");
                if (parts.length < 2) {
                    out.println("Error: falta el valor del salt.");
                    return;
                }
                int salt = Integer.parseInt(parts[1]);
                chat.validationSolution(salt, this);
            } catch (NumberFormatException e) {
                out.println("Error: el salt debe ser un número entero.");
            } catch (NoSuchAlgorithmException e) {
                System.err.println("Error de algoritmo hash: " + e.getMessage());
            }

        } else if (msg.equals(Protocol.DISCONNECT)) {
            out.println("Bye!");
            running = false; // Sale del while y ejecuta el finally

        } else {
            out.println("Opción no válida. Por favor, selecciona una de las alternativas disponibles e inténtalo " +
                    "nuevamente.");
            sendCommandsHelp();
        }
    }

    @Override
    public void propertyChange(PropertyChangeEvent evt) {
        // Solo reenviamos eventos (end, difficulty) a clientes que ya aceptaron entrar al pool
        if (out == null || !accepted) return;

        if ("difficulty".equals(evt.getPropertyName())) {
            accepted = false; // tiene que volver a contestar S o N
            String newValue = String.valueOf(evt.getNewValue());
            String diffText = newValue.split("\\s+")[1];
            out.println(newValue);
            out.println("La dificultad ha cambiado a " + diffText
                    + " ceros. ¿Deseas seguir minando o desconectarte? [S/N]:");
        } else {
            out.println(evt.getNewValue());
        }
    }
}