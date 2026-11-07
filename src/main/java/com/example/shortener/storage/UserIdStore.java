package com.example.shortener.storage;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

public class UserIdStore {
    private final Path path;

    public UserIdStore(Path path) { this.path = path; }

    public UUID loadOrCreate() {
        try {
            if (Files.exists(path)) {
                return UUID.fromString(Files.readString(path).trim());
            }
            UUID id = UUID.randomUUID();
            Files.writeString(path, id.toString());
            return id;
        } catch (IOException | IllegalArgumentException e) {
            System.err.println("Не удалось загрузить/сохранить UUID: " + e.getMessage());
            return UUID.randomUUID();
        }
    }
}