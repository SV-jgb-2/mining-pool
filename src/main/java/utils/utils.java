package utils;

import java.util.concurrent.ThreadLocalRandom;

public class utils {
    public int getNumRandom() {
        return ThreadLocalRandom.current().nextInt(0, 17);
    }
}
