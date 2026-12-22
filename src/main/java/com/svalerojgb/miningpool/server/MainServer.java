package com.svalerojgb.miningpool.server;

import java.io.IOException;

public class MainServer {
    static void main() throws IOException {
        new EchoServer().start(3000);
    }
}
