package com.expenseiq.app;

import com.expenseiq.server.ApiServer;

public class Main {
    public static void main(String[] args) throws Exception {
        new ApiServer().start(8080);
    }
}
