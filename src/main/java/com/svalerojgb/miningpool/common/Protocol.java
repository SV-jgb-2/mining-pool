package com.svalerojgb.miningpool.common;

public class Protocol {
    // Mensajes Cliente -> Servidor
    public static final String CONNECT = "connect";
    public static final String ACK = "conexión-confirmada";
    public static final String SOL = "solución";
    public static final String NEXT_RANGE = "next_range";
    public static final String TX = "tx";
    public static  final String DISCONNECT = "disconnect";

    // Mensajes Servidor -> Cliente
    public static final String NEW_REQUEST = "new_request";
    public static final String END = "Bloque finalizado";

    // TRAMA
    public static final int BLOCK_INTERVAL_SECONDS = 120;
    // Transacciones enviadas por clientes necesarias para lanzar un bloque propio
    public static final int TRANS_FOR_BLOCK = 3;
    // Transacciones pactadas por trama
    public static final int MAXTRANS = 20;
    // Cuentas simuladas
    public static final  String[] COUNTS = {"a1", "a2","a3","b1", "b2", "b3","c1", "c2", "c3",
            "d1", "d2","d3","f1", "f2", "f3","g1", "g2", "g3"};
    public static final int maxPosition = COUNTS.length;
    // Dificultad
    public static final String DIFFICULTY = "dificultad";
    public static final int DEFAULT_DIFFICULTY = 2;
    public static final String YES = "S";
    public static final String NO = "N";
}
