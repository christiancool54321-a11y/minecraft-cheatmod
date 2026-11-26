package com.example.cheatmenu.core;

import java.util.ArrayDeque;

/** Queued command sender (1 command / 2 ticks) so bulk toggles never trip server spam limits. */
public final class Cmd {
    private static final ArrayDeque<String> QUEUE = new ArrayDeque<>();
    private Cmd() {}

    public static void run(String command) {
        if (command == null) return;
        String c = command.trim();
        if (c.startsWith("/")) c = c.substring(1);
        if (!c.isEmpty()) QUEUE.add(c);
    }
    static void pump(Platform p) { String c = QUEUE.poll(); if (c != null) p.command(c); }
    public static void clear() { QUEUE.clear(); }
    public static int pending() { return QUEUE.size(); }
}
