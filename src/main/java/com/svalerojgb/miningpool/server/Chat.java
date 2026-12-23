package com.svalerojgb.miningpool.server;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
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

    // Clientes
    // CopyOnWriteArrayList es thread-safe y permite iterar sin ConcurrentModificationException
    // (ideal para listas de conexiones que se leen mucho y cambian poco).
    private  final CopyOnWriteArrayList<EchoThread> sessionsClients = new CopyOnWriteArrayList<>();

    public void addClient(EchoThread client) {
        // operación atómica: evista duplicados si manda connect dos veces
        sessionsClients.addIfAbsent(client);
    }

    public void removeClient(EchoThread client) {
        sessionsClients.remove(client);
    }

    public int getClientCount() {
        return sessionsClients.size();
    }
}
