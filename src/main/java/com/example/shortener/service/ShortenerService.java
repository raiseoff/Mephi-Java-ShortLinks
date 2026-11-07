package com.example.shortener.service;

import com.example.shortener.model.*;
import com.example.shortener.notification.NotificationService;
import com.example.shortener.repository.LinkRepository;
import com.example.shortener.util.CodeGenerator;
import com.example.shortener.util.CodeNormalizer;
import com.example.shortener.util.UrlValidator;

import java.time.Duration;
import java.time.Instant;
import java.util.*;

public class ShortenerService {
    private final LinkRepository repository;
    private final NotificationService notifications;
    private final CodeGenerator codeGenerator;
    private final Duration ttl;
    private final String domain;

    public ShortenerService(LinkRepository repository,
                            NotificationService notifications,
                            CodeGenerator codeGenerator,
                            Duration ttl,
                            String domain) {
        this.repository = repository;
        this.notifications = notifications;
        this.codeGenerator = codeGenerator;
        this.ttl = ttl;
        this.domain = domain;
    }

    public String getDomain() { return domain; }

    public CreatedLink create(UUID ownerId, String originalUrl, Integer maxVisits) {
        UrlValidator.validate(originalUrl);

        int limit = maxVisits == null ? -1 : maxVisits;
        if (limit == 0 || limit < -1) {
            throw new IllegalArgumentException("Лимит переходов должен быть положительным числом");
        }

        String code;
        do {
            code = codeGenerator.next();
        } while (repository.exists(code));

        Instant now = Instant.now();
        ShortLink link = new ShortLink(code, originalUrl, ownerId, limit, now, now.plus(ttl));
        repository.save(link);
        return new CreatedLink(code, link.getExpiresAt());
    }

    public List<LinkInfo> list(UUID ownerId) {
        Instant now = Instant.now();
        List<LinkInfo> result = new ArrayList<>();
        for (ShortLink link : repository.findByOwner(ownerId)) {
            result.add(link.snapshot(now));
        }
        result.sort(Comparator.comparing(LinkInfo::createdAt));
        return result;
    }

    public AccessResult access(String rawCodeOrUrl) {
        String code = CodeNormalizer.normalize(rawCodeOrUrl);
        ShortLink link = repository.findByCode(code).orElse(null);
        if (link == null) return AccessResult.notFound();

        ShortLink.VisitResult visit = link.tryVisit(Instant.now());
        return switch (visit.status()) {
            case EXPIRED -> {
                if (link.markExpiredNotified()) notifyExpired(link);
                repository.remove(code);
                yield AccessResult.expired();
            }
            case LIMIT_REACHED -> AccessResult.limitReached();
            case OK -> AccessResult.ok(visit.originalUrl());
        };
    }

    public void editLimit(UUID ownerId, String rawCodeOrUrl, int newMax) {
        if (newMax < 1) {
            throw new IllegalArgumentException("Лимит переходов должен быть >= 1");
        }
        String code = CodeNormalizer.normalize(rawCodeOrUrl);
        ShortLink link = repository.findByCode(code)
                .orElseThrow(() -> new IllegalArgumentException("Ссылка не найдена"));

        if (link.isExpired(Instant.now())) {
            throw new IllegalArgumentException("Срок действия ссылки уже истёк");
        }
        link.updateLimit(ownerId, newMax);
    }

    public void delete(UUID ownerId, String rawCodeOrUrl) {
        String code = CodeNormalizer.normalize(rawCodeOrUrl);
        ShortLink link = repository.findByCode(code)
                .orElseThrow(() -> new IllegalArgumentException("Ссылка не найдена"));

        if (!link.getOwnerId().equals(ownerId)) {
            throw new IllegalArgumentException("Удалять ссылку может только её создатель");
        }
        repository.remove(code);
    }

    public List<String> drainNotifications(UUID ownerId) {
        return notifications.drain(ownerId);
    }

    public void checkAndNotify() {
        Instant now = Instant.now();
        for (ShortLink link : repository.findAll()) {
            if (link.isExpired(now)) {
                if (link.markExpiredNotified()) notifyExpired(link);
                repository.remove(link.getCode());
                continue;
            }
            if (link.isLimitReached() && link.markLimitNotified()) {
                notifyLimit(link);
            }
        }
    }

    private void notifyLimit(ShortLink link) {
        notifications.add(link.getOwnerId(),
                "Лимит переходов по ссылке " + domain + link.getCode() + " исчерпан.");
    }

    private void notifyExpired(ShortLink link) {
        notifications.add(link.getOwnerId(),
                "Срок действия ссылки " + domain + link.getCode() + " истёк.");
    }
}