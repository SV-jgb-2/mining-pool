package com.svalerojgb.miningpool.common;

public class Protocol {
    // Mensajes Cliente -> Servidor
    public static final String CONNECT = "connect";
    public static final String ACK = "ack";
    public static final String SOL = "sol";
    public static  final String DISCONNECT = "disconnect";

    // Mensajes Servidor -> Cliente
    public static final String NEW_REQUEST = "new_request";
    public static final String END = "end";

    // TRAMA
    // Transacciones pactadas por trama
    public static final int MAXTRANS = 20;
    // Cuentas simuladas
    public static final  String[] COUNTS = {"a1", "a2","a3","b1", "b2", "b3","c1", "c2", "c3",
            "d1", "d2","d3","f1", "f2", "f3","g1", "g2", "g3"};
}
