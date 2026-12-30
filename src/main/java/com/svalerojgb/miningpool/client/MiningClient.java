package com.svalerojgb.miningpool.client;

import com.svalerojgb.miningpool.common.HasCalculator;
import com.svalerojgb.miningpool.common.Protocol;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.IllegalCharsetNameException;
import java.security.NoSuchAlgorithmException;

public class MiningClient {

    // volatile: el hilo que escucha al servidor pone cancelled = true al llegar "end",
    // y el hilo minero debe ver ese cambio al instante desde RAM para frenar el bucle.
    private volatile boolean cancelled = false;
    private PrintWriter out;

    public void connect(String host, int port) {
        try (Socket socket = new Socket(host, port);
             BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
             PrintWriter writer = new PrintWriter(socket.getOutputStream(), true)) {

            this.out = writer;
            System.out.println("Conectado al servidor " + host + ":" + port);

            // Handshake inicial (equivale a escribir "connect" en nc)
            out.println(Protocol.CONNECT);

            //  Bucle principal: escucha constantemente órdenes del servidor
            String msg;
            while ((msg = in.readLine()) != null) {
                System.out.println("[server] " + msg);
                handleServerMessage(msg.trim());
            }

        } catch (IOException e) {
            System.err.println("Desconectado del servidor: " + e.getMessage());
        }
    }

    private void handleServerMessage(String msg) {
        if (msg.startsWith(Protocol.NEW_REQUEST + " ")) {
            // Confirmamos qal servidor que recibimos la petición
            out.println(Protocol.ACK);

            // separaso la trama
            String[] parts = msg.split(" ",3);
            String[] range = parts[1].split("-");
            int start = Integer.parseInt(range[0]);
            int end = Integer.parseInt(range[1]);
            String trama = parts[2];

            // lanzamos el minado en un hilo aparte
            cancelled = false;
            startMining(trama,start,end);

        } else if (msg.equals(Protocol.END)) {
            cancelled = true;
            System.out.println("Minado detenido: ya se encontró la solución.");
        }
    }

    private void startMining(String trama, int start, int end) {
        // Lanzamos el minado en un hilo aparte para NO bloquear in.readLine()
        // y poder enterarnos si llega un "end" mientras estamos buscando.
        new Thread(() -> {
            System.out.println("Minando rango " + start + "-" + end + "...");

            // si llega end, se break al instante
            for (int salt = start; salt <= end && !cancelled; salt ++) {
                try {
                    if (HasCalculator.validate(trama, salt, 2)) {
                        System.out.println("¡SLUCIÓN ENCONTRADA! salt = " + salt);
                        out.println(Protocol.SOL + " " + salt);
                        break; // Encontramos la solcuciṕn
                    }
                } catch (NoSuchAlgorithmException e) {
                    throw new RuntimeException(e);
                }
            }

        }).start();
    }
}
