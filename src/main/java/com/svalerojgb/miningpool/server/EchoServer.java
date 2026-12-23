package com.svalerojgb.miningpool.server;

import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;

// Se convierte en subscriptor del patrón observador
public class EchoServer extends Thread {
    public void start(int port) throws IOException {
        System.out.println("EchoServerStart");
        ServerSocket serverSocket = new ServerSocket(port); // abre el puerto y se queda a la espera de que se conecten clientes

        Chat chat = new Chat();
        Socket client; // inicia la concexión (cada cliente tiene el suyo)
        while (true) {
            client = serverSocket.accept(); // llega el cliente y le devuelve su socket
            System.out.println("EchoServer accept");

            new EchoThread(client, chat).start(); // manda a cada cliente que se conecte a un hilo y le pasa el chat
        }
    }
}
