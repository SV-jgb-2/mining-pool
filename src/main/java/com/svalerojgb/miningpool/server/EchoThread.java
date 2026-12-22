package com.svalerojgb.miningpool.server;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.PrintWriter;
import java.net.Socket;
import java.io.InputStreamReader;

public class EchoThread extends Thread{
    private Socket client;

    public EchoThread(Socket client) { // recibe el socket del cliente para tabajar con él
        this.client = client;
    }

    @Override
    public void run() throws RuntimeException {
        try {
            // tengo conexión
            BufferedReader in = new BufferedReader(new InputStreamReader(client.getInputStream()));
            PrintWriter out = new PrintWriter(client.getOutputStream(), true);

            String msg;
            while ((msg = in.readLine()) != null) { // se queda eneperando que el cliente envie ina línea de texto
                System.out.println("[client]" + msg); // imprime el msg que envia el cliente
                out.println("[server " + Thread.currentThread() + " )] " + msg);  // envia texto al cliente
            }
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        finally {
            try {
                client.close();
            } catch (IOException e) {
                System.err.println("Cliente desconectado o error de red: " + e.getMessage());
            }
        }
    }
}
