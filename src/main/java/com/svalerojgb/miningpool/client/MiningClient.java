package com.svalerojgb.miningpool.client;

import com.svalerojgb.miningpool.common.HasCalculator;
import com.svalerojgb.miningpool.common.Protocol;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.security.NoSuchAlgorithmException;
import java.util.Scanner;
import java.util.concurrent.atomic.AtomicBoolean;

public class MiningClient {

    // Número de hilos que reparten cada rango dentro de un mismo cliente (entre 2 y 4)
    private static final int WORKER_THREADS = Math.max(2, Math.min(4, Runtime.getRuntime().availableProcessors()));

    // volatile: cada vez que empieza una ronda o se detiene el minado, cambiamos currentRound
    // y el hilo minero anterior ve el cambio al instante desde RAM para frenar su bucle.
    private volatile int currentRound = 0;
    private volatile int difficulty = Protocol.DEFAULT_DIFFICULTY; // ambos hilos: lo escribe el hilo que lee del socket y lo lee al iniciar el minado.
    private PrintWriter out;

    public void connect(String host, int port) {
        try (Socket socket = new Socket(host, port);
             BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
             PrintWriter writer = new PrintWriter(socket.getOutputStream(), true)) {

            this.out = writer;
            System.out.println("MC: Conectado al servidor " + host + ":" + port);

            // Handshake inicial (equivale a escribir "connect" en nc)
            out.println(Protocol.CONNECT);

            Thread consoleThread = new Thread(() -> {
                Scanner sc = new Scanner(System.in);
                while (!socket.isClosed() && sc.hasNextLine()) {
                    String line = sc.nextLine().trim();
                    if (!line.isEmpty() && !socket.isClosed()) {
                        out.println(line); // Lo envía por el socket al servidor
                    }
                }
            }, "Client-console");
            consoleThread.setDaemon(true); // el cliente se cierra al desconectar del servidor
            consoleThread.start();
            //   escucha constantemente órdenes del servidor
            String msg;
            while ((msg = in.readLine()) != null) {
                System.out.println("[server:MC] " + msg);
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
            String[] parts = msg.split("\\s+", 3);
            String[] range = parts[1].split("-");
            int start = Integer.parseInt(range[0]);
            int end = Integer.parseInt(range[1]);
            String trama = parts[2];

            // lanzamos el minado en un hilo aparte
            startMining(trama, start, end);

        } else if (msg.startsWith(Protocol.DIFFICULTY + " ")) {
            currentRound++; // cancela cualquier minado anterior que siguiera corriendo
            this.difficulty = Integer.parseInt(msg.split("\\s+")[1]);
            System.out.println("Dificultad negociada con el servidor: " + this.difficulty);

        } else if (msg.equals(Protocol.END)) {
            currentRound++;
            System.out.println("Minado detenido: ya se encontró la solución.");
        }
    }

    private void startMining(String trama, int start, int end) {
        // Lanzamos un coordinador en otro hilo para NO bloquear in.readLine()
        // y poder enterarnos si llega un "end" o cambio de dificultad mientras estamos buscando.
        int myRound = ++currentRound;
        int myDifficulty = this.difficulty;

        new Thread(() -> {
            int total = end - start + 1;
            int numThreads = Math.min(WORKER_THREADS, total);
            int chunkSize = (total + numThreads - 1) / numThreads; // redondeo hacia arriba
            AtomicBoolean found = new AtomicBoolean(false);
            Thread[] workers = new Thread[numThreads];

            System.out.println("Minando rango " + start + "-" + end
                    + " con " + numThreads + " hilos (dificultad " + myDifficulty + ")...");

            for (int i = 0; i < numThreads; i++) {
                int subStart = start + i * chunkSize;
                int subEnd = Math.min(end, subStart + chunkSize - 1);
                if (subStart > subEnd) break;

                int workerId = i + 1;
                workers[i] = new Thread(() -> {
                    // si otro hilo encuentra solución o cambia currentRound, se frena al instante
                    for (int salt = subStart; salt <= subEnd && !found.get() && currentRound == myRound; salt++) {
                        try {
                            if (HasCalculator.validate(trama, salt, myDifficulty)) {
                                // compareAndSet asegura que solo UN hilo envíe la solución
                                if (found.compareAndSet(false, true) && currentRound == myRound) {
                                    System.out.println("[Hilo-" + workerId + "] ¡SOLUCIÓN ENCONTRADA! salt = " + salt);
                                    out.println(Protocol.SOL + " " + salt);
                                }
                                break;
                            }
                        } catch (NoSuchAlgorithmException e) {
                            throw new RuntimeException(e);
                        }
                    }
                }, "Miner-" + workerId);
                workers[i].start();
            }

            // Esperamos a que terminen todos los hilos de este rango
            for (Thread worker : workers) {
                if (worker == null) continue;
                try {
                    worker.join();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                }
            }

            // Si ningún hilo encontró solución y la ronda sigue activa, pedimos otro rango
            if (!found.get() && currentRound == myRound) {
                System.out.println("Rango " + start + "-" + end + " agotado, pidiendo siguiente rango...");
                out.println(Protocol.NEXT_RANGE);
            }

        }, "Mining-Coordinator").start();
    }
}
