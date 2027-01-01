package com.svalerojgb.miningpool.common;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

public class HasCalculator {

    public static String sha256(String trama) throws NoSuchAlgorithmException{
        try {
            MessageDigest sha = MessageDigest.getInstance("SHA-256");
            byte [] digest = sha.digest(trama.getBytes(StandardCharsets.UTF_8)); // ya tenemos el mensaje hash

            // ahora lo convertimos a una cadena hexadecimal
            StringBuilder hexString = new StringBuilder();

            for(byte b : digest){
                hexString.append(String.format("%02x", b));
            }
            return  hexString.toString();

        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("Algoritmo SHA-256 no disponible", e);
        }
    }

    public static boolean validate(String trama, int saltSolution, int level) throws NoSuchAlgorithmException {
        String prefix = "0".repeat(level);
        String hash = sha256(trama + saltSolution);
        return hash.startsWith(prefix);
    }
}
