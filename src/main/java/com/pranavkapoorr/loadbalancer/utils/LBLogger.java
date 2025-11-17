package com.pranavkapoorr.loadbalancer.utils;

import java.time.Instant;

public final class LBLogger {
    public static void info(String msg) {
        System.out.printf("%s [INFO] %s%n", Instant.now(), msg);
    }
    public static void warn(String msg) {
        System.out.printf("%s [WARN] %s%n", Instant.now(), msg);
    }
    public static void error(String msg, Throwable t) {
        System.out.printf("%s [ERROR] %s - %s%n", Instant.now(), msg, t.getMessage());
    }
}