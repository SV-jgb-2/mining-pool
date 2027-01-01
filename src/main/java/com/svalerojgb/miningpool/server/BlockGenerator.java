package com.svalerojgb.miningpool.server;

import com.svalerojgb.miningpool.common.Protocol;
import utils.utils;

public class BlockGenerator extends Thread {

    private final utils util = new utils();

    int trans;

    public BlockGenerator() {
        trans = (util.getNumRandom(Protocol.maxPosition) + 1);
    }

    // if trans > 20 añadir R ++
    public StringBuilder plot() {
        trans = (util.getNumRandom(Protocol.maxPosition) + 1);

        StringBuilder trama;
        trama = new StringBuilder();
        int count = 0;
        while(count < trans) {
            int btc = ((util.getNumRandom(Protocol.maxPosition) + 1 ) * (util.getNumRandom(Protocol.maxPosition) + 1));
            int originPosition = util.getNumRandom(Protocol.maxPosition);
            int destinationPosition = util.getNumRandom(Protocol.maxPosition);
            if(originPosition == destinationPosition) originPosition = (originPosition + 1) % Protocol.COUNTS.length;
            trama.append("mv" + "|").append(btc).append("|").append(Protocol.COUNTS[originPosition]).append("|").append(Protocol.COUNTS[destinationPosition]).append(";");
            count ++;
        }
        return trama;
    }
}
