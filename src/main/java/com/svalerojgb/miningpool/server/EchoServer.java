package com.svalerojgb.miningpool.server;

import com.svalerojgb.miningpool.common.Protocol;
import utils.utils;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class EchoServer {

    public void start(int port) throws IOException {
        System.out.println("EchoServerStart");
        ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();
        try (ServerSocket serverSocket = new ServerSocket(port)) {

            Chat chat = new Chat();
            utils util = new utils();
            // Dificultad inicial aleatoria (1 a 4) sincronizada en chat desde el principio
            chat.setDifficulty(util.getNumRandom(4) + 1);

            // Arranca un hilo temporizador que cambia dificultad y lanza bloque sin bloquear accept()
            scheduler.scheduleAtFixedRate(() -> {
                try {
                    if (chat.getClientCount() == 0) return;
                    int newDifficulty;
                    do {
                        newDifficulty = util.getNumRandom(4) + 1;
                    } while (newDifficulty == chat.getDifficulty());
                    chat.setDifficulty(newDifficulty); // actualiza chat y avisa a TODOS los clientes
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }, Protocol.BLOCK_INTERVAL_SECONDS, Protocol.BLOCK_INTERVAL_SECONDS, TimeUnit.SECONDS);

            while (true) {
                Socket client = serverSocket.accept(); // llega el cliente y le devuelve su socket
                System.out.println("EchoServer accept");
                new EchoThread(client, chat).start(); // lanza un hilo por cliente pasándole el mismo chat
            }
        } finally {
            scheduler.shutdown();
        }
    }
}