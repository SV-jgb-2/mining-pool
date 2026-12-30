package com.svalerojgb.miningpool.client;

import java.io.IOException;


public class MainClient {
     void main() throws IOException {
         new MiningClient().connect("localhost", 3000);
     }

}
