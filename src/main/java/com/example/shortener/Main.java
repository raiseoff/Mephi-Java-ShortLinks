package com.example.shortener;

import com.example.shortener.cli.ConsoleApp;
import com.example.shortener.config.AppConfig;
import com.example.shortener.notification.InMemoryNotificationService;
import com.example.shortener.notification.NotificationService;
import com.example.shortener.repository.InMemoryLinkRepository;
import com.example.shortener.repository.LinkRepository;
import com.example.shortener.service.ShortenerService;
import com.example.shortener.storage.UserIdStore;
import com.example.shortener.util.SequenceCodeGenerator;

import java.nio.file.Path;
import java.util.UUID;

public class Main {

    public static void main(String[] args) {
        AppConfig config = AppConfig.load();

        LinkRepository repository = new InMemoryLinkRepository();
        NotificationService notifications = new InMemoryNotificationService();

        ShortenerService service = new ShortenerService(
                repository,
                notifications,
                new SequenceCodeGenerator(config.codeStart()),
                config.ttl(),
                config.domain()                         // FIX: domain из конфига
        );

        UUID userId = new UserIdStore(Path.of(".shortener_user_id")).loadOrCreate();

        startNotificationThread(service, config.checkIntervalSeconds());

        new ConsoleApp(service, userId, config.domain()).run();   // FIX: domain в ConsoleApp
    }

    private static void startNotificationThread(ShortenerService service, long intervalSeconds) {
        int intervalMs = (int) (intervalSeconds * 1000);
        Thread thread = new Thread(() -> {
            while (!Thread.currentThread().isInterrupted()) {
                try {
                    Thread.sleep(intervalMs);
                    service.checkAndNotify();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                } catch (RuntimeException e) {
                    System.err.println("Ошибка в потоке уведомлений: " + e.getMessage());
                }
            }
        }, "notification-thread");
        thread.setDaemon(true);
        thread.start();
    }
}