package com.svalerojgb.miningpool.server;

import com.svalerojgb.miningpool.common.Protocol;
import utils.utils;

public class BlockGenerator extends Thread {

    private final utils util = new utils();

    int trans;

    public BlockGenerator() {
        trans = (util.getNumRandom() + 1);
        plot();
    }

    // if trans > 20 añadir R ++
    public StringBuilder plot() {
        trans = (util.getNumRandom() + 1);

        StringBuilder trama;
        trama = new StringBuilder();
        int count = 0;
        while(count <= trans) {
            int btc = ((util.getNumRandom() + 1 ) * (util.getNumRandom() + 1));
            int originPosition = util.getNumRandom();
            int destinationPosition = util.getNumRandom();
            if(originPosition == destinationPosition) originPosition ++;
            trama.append("mv" + "|").append(btc).append("|").append(Protocol.COUNTS[originPosition]).append("|").append(Protocol.COUNTS[destinationPosition]).append(";");
            count ++;
        }
        return trama;
    }
}
