package com.svalerojgb.miningpool.server;

import com.svalerojgb.miningpool.common.Protocol;

import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.PrintWriter;
import java.net.Socket;
import java.io.InputStreamReader;
import java.util.List;

public class EchoThread extends Thread implements PropertyChangeListener{
    private final Socket client;
    private final Chat chat;
    private BufferedReader in;
    private PrintWriter out;
    private volatile boolean running = true; // garntiza visibildad entre hilos
    // User defined
    private String userName;

    public EchoThread(Socket client, Chat chat) { // recibe el socket del cliente para tabajar con él
        this.client = client;
        this.chat = chat;

        chat.addPropertyChangeListener(this);
    }

    @Override
    public void run() throws RuntimeException {
        try {
            // tengo conexión
            in = new BufferedReader(new InputStreamReader(client.getInputStream()));
            out = new PrintWriter(client.getOutputStream(), true);

            String msg;
            while (running && (msg = in.readLine()) != null) { // se queda eneperando que el cliente envie ina línea de texto
                System.out.println("[client]" + msg); // imprime el msg que envia el cliente
                processMessage(msg.trim());
            }
        } catch (IOException e) {
            System.out.println("Cliente desconectado abruptamente: " + e.getMessage());
        }
        finally {
            // limpiamos estado y listeners ANTES de cerrar el socket
            chat.removeClient(this);
            chat.removePropertyChangeListener(this);
            System.out.println("Cliente eliminado. Total conectados: " + chat.getClientCount());
            try {
                // cerramos socket
                if (!client.isClosed())
                    client.close();
            } catch (IOException e) {
                System.err.println("Error cerrando socket: " + e.getMessage());
            }
        }
    }

    //Implementación del protocolo, se parsea lo que llega del cliente
    private void processMessage(String msg) {
        if (msg.equals(Protocol.CONNECT)) {
            chat.addClient(this);
            String answer = Protocol.ACK + " - " + chat.getClientCount() + " total clients";
            System.out.println("[server] " + answer);
            out.println(answer);

        } else if (msg.equals(Protocol.DISCONNECT)) {
            out.println("Bye!");
            running = false; // Sale del while  y ejecuta el finally

        } else {
            // todo De momento, cualquier otro texto lo retransmitimos al chat para probar el Observer
            chat.addMessage(msg);
        }
    }

    @Override
    public void propertyChange(PropertyChangeEvent evt) {
        if (out != null)
            out.println("Mensaje recibido: " + evt.getNewValue());
    }
}
