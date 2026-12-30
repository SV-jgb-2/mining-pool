package com.svalerojgb.miningpool.server;

import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

// Se convierte en subscriptor del patrón observador
public class EchoServer extends Thread {
    public void start(int port) throws IOException {
        System.out.println("EchoServerStart");
        try (ServerSocket serverSocket = new ServerSocket(port)) {

            Chat chat = new Chat();
            Socket client; // inicia la concexión (cada cliente tiene el suyo)

            // Arranca un hilo temporizador que llama a startNewBlock() periódicamente sin bloquear accept()
            ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();
            scheduler.scheduleAtFixedRate(() -> {
                chat.startNewBlock();
            }, 10, 20, TimeUnit.SECONDS); // <-- para probar: espera 10s y repite cada 20s (para entrega: 5, TimeUnit.MINUTES)
            while (true) {
                client = serverSocket.accept(); // llega el cliente y le devuelve su socket
                System.out.println("EchoServer accept");

                new EchoThread(client, chat).start(); // manda a cada cliente que se conecte a un hilo y le pasa el chat
            }
        } // abre el puerto y se queda a la espera de que se conecten clientes
    }
}
