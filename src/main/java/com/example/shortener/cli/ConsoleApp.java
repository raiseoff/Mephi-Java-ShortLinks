package com.example.shortener.cli;

import com.example.shortener.model.AccessResult;
import com.example.shortener.model.CreatedLink;
import com.example.shortener.model.LinkInfo;
import com.example.shortener.service.ShortenerService;

import java.awt.Desktop;
import java.net.URI;
import java.util.*;
import java.util.function.Consumer;

public class ConsoleApp {
    private final ShortenerService service;
    private final UUID userId;
    private final String domain;   // FIX: из конфига
    private final Map<String, Consumer<String[]>> handlers = new HashMap<>();

    public ConsoleApp(ShortenerService service, UUID userId, String domain) {  // FIX
        this.service = service;
        this.userId = userId;
        this.domain = domain;
        registerHandlers();
    }

    public void run() {
        System.out.println("=== Сервис сокращения ссылок ===");
        System.out.println("Ваш UUID: " + userId);
        System.out.println("Введите help для списка команд.");

        try (Scanner scanner = new Scanner(System.in)) {
            while (true) {
                System.out.print("> ");
                if (!scanner.hasNextLine()) return;

                String line = scanner.nextLine().trim();
                if (line.isEmpty()) continue;

                String[] parts = line.split("\\s+", 3);
                String command = parts[0].toLowerCase(Locale.ROOT);
                if ("exit".equals(command)) return;

                Consumer<String[]> handler = handlers.get(command);
                if (handler == null) {
                    System.out.println("Неизвестная команда. Введите help.");
                    continue;
                }
                try {
                    handler.accept(parts);
                } catch (IllegalArgumentException e) {
                    System.out.println("Ошибка: " + e.getMessage());
                }
            }
        }
    }

    private void registerHandlers() {
        handlers.put("help", a -> printHelp());
        handlers.put("whoami", a -> System.out.println(userId));
        handlers.put("create", this::handleCreate);
        handlers.put("list", a -> handleList());
        handlers.put("open", this::handleOpen);
        handlers.put("edit", this::handleEdit);
        handlers.put("delete", this::handleDelete);
        handlers.put("notifications", a -> handleNotifications());
    }

    private void handleCreate(String[] parts) {
        if (parts.length < 2) {
            throw new IllegalArgumentException("Использование: create <url> [maxVisits]");
        }
        Integer max = parts.length == 3 ? parseIntOrThrow(parts[2]) : null;
        CreatedLink created = service.create(userId, parts[1], max);

        System.out.println("Короткая ссылка: " + domain + created.code());   // FIX
        System.out.println("Код: " + created.code());
        System.out.println("Действует до: " + created.expiresAt());
        System.out.println("Лимит переходов: "
                + (max == null ? "без ограничения" : max));
    }

    private void handleList() {
        List<LinkInfo> infos = service.list(userId);
        if (infos.isEmpty()) {
            System.out.println("У вас пока нет ссылок.");
            return;
        }
        System.out.printf("%-8s %-10s %-10s %-25s %-15s %s%n",
                "Код", "Переходы", "Лимит", "Истекает", "Статус", "URL");
        for (LinkInfo info : infos) {
            String limit = info.maxVisits() < 0 ? "∞" : String.valueOf(info.maxVisits());
            String visits = info.visits() + "/" + limit;
            System.out.printf("%-8s %-10s %-10s %-25s %-15s %s%n",
                    info.code(), visits, limit, info.expiresAt(),
                    info.status(), info.originalUrl());
        }
    }

    private void handleOpen(String[] parts) {
        if (parts.length < 2) {
            throw new IllegalArgumentException("Использование: open <код|URL>");
        }
        AccessResult result = service.access(parts[1]);

        switch (result.status()) {
            case OK -> openInBrowser(result.originalUrl());
            case EXPIRED -> System.out.println("Ссылка недоступна: срок действия истёк.");
            case LIMIT_REACHED -> System.out.println("Ссылка недоступна: лимит переходов исчерпан.");
            case NOT_FOUND -> System.out.println("Ссылка не найдена.");
        }
    }

    private void openInBrowser(String url) {
        System.out.println("Открываю: " + url);
        try {
            if (Desktop.isDesktopSupported()
                    && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(new URI(url));
            } else {
                System.out.println("Браузер недоступен. Откройте вручную: " + url);
            }
        } catch (Exception e) {
            System.out.println("Не удалось открыть браузер. Откройте вручную: " + url);
        }
    }

    private void handleEdit(String[] parts) {
        if (parts.length < 3) {
            throw new IllegalArgumentException("Использование: edit <код> <maxVisits>");
        }
        int newMax = parseIntOrThrow(parts[2]);
        service.editLimit(userId, parts[1], newMax);
        System.out.println("Лимит обновлён: " + newMax);
    }

    private void handleDelete(String[] parts) {
        if (parts.length < 2) {
            throw new IllegalArgumentException("Использование: delete <код>");
        }
        service.delete(userId, parts[1]);
        System.out.println("Ссылка удалена.");
    }

    private void handleNotifications() {
        List<String> messages = service.drainNotifications(userId);
        if (messages.isEmpty()) {
            System.out.println("Новых уведомлений нет.");
            return;
        }
        messages.forEach(m -> System.out.println(" - " + m));
    }

    private void printHelp() {
        System.out.println("""
                Команды:
                  create <url> [maxVisits] — создать короткую ссылку
                  list                     — список ваших ссылок
                  open <код|URL>           — перейти по короткой ссылке
                  edit <код> <maxVisits>   — изменить лимит переходов
                  delete <код>             — удалить ссылку
                  notifications            — показать и очистить уведомления
                  whoami                   — показать UUID
                  exit                     — выход
                """);
    }

    private static int parseIntOrThrow(String s) {
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Ожидалось целое число, получено: \"" + s + "\"");
        }
    }
}