package com.dexter.client.hud;

import java.util.ArrayDeque;
import java.util.Deque;

public final class Notifications {
    public record Entry(String text, long createdAt) {}

    private static final Deque<Entry> QUEUE = new ArrayDeque<>();
    public static final long LIFETIME_MS = 2200;

    private Notifications() {}

    public static void push(String text) {
        QUEUE.addLast(new Entry(text, System.currentTimeMillis()));
        while (QUEUE.size() > 4) QUEUE.removeFirst();
    }

    public static java.util.List<Entry> active() {
        long now = System.currentTimeMillis();
        QUEUE.removeIf(e -> now - e.createdAt() > LIFETIME_MS);
        return new java.util.ArrayList<>(QUEUE);
    }
}
