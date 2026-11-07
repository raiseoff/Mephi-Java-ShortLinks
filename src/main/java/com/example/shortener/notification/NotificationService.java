package com.example.shortener.notification;

import java.util.List;
import java.util.UUID;

public interface NotificationService {
    void add(UUID userId, String message);
    List<String> drain(UUID userId);
}