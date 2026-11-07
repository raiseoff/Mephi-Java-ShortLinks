package com.example.shortener.notification;

import java.util.*;

public class InMemoryNotificationService implements NotificationService {
    private final Map<UUID, Queue<String>> queues = new HashMap<>();

    @Override
    public void add(UUID userId, String message) {
        queues.computeIfAbsent(userId, k -> new LinkedList<>()).add(message);
    }

    @Override
    public List<String> drain(UUID userId) {
        Queue<String> queue = queues.get(userId);
        if (queue == null) return List.of();
        List<String> result = new ArrayList<>();
        String msg;
        while ((msg = queue.poll()) != null) {
            result.add(msg);
        }
        return result;
    }
}