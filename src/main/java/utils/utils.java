package utils;

import java.util.concurrent.ThreadLocalRandom;

public class utils {

    public int getNumRandom(int maxExc) {

        return ThreadLocalRandom.current().nextInt(0, maxExc);
    }

}
