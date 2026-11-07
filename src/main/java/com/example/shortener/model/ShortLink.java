package com.example.shortener.model;

import java.time.Instant;
import java.util.UUID;

public class ShortLink {
    private final String code;
    private final String originalUrl;
    private final UUID ownerId;
    private final Instant createdAt;
    private final Instant expiresAt;

    private int maxVisits;   // -1 = без ограничения
    private int visits;
    private boolean limitNotified;
    private boolean expiredNotified;

    public ShortLink(String code, String originalUrl, UUID ownerId,
                     int maxVisits, Instant createdAt, Instant expiresAt) {
        this.code = code;
        this.originalUrl = originalUrl;
        this.ownerId = ownerId;
        this.maxVisits = maxVisits;
        this.createdAt = createdAt;
        this.expiresAt = expiresAt;
    }

    public VisitResult tryVisit(Instant now) {
        if (isExpired(now)) return VisitResult.expired();
        if (isLimitReached()) return VisitResult.limitReached();

        visits++;
        return VisitResult.ok(originalUrl);
    }

    public void updateLimit(UUID requester, int newMax) {
        if (!ownerId.equals(requester)) {
            throw new IllegalArgumentException("Изменять ссылку может только её создатель");
        }
        this.maxVisits = newMax;
        if (visits < maxVisits) this.limitNotified = false;
    }

    public boolean markLimitNotified() {
        if (limitNotified) return false;
        limitNotified = true;
        return true;
    }

    public boolean markExpiredNotified() {
        if (expiredNotified) return false;
        expiredNotified = true;
        return true;
    }

    public boolean isExpired(Instant now) {
        return !now.isBefore(expiresAt);
    }

    public boolean isLimitReached() {
        return maxVisits >= 0 && visits >= maxVisits;
    }

    public LinkInfo snapshot(Instant now) {
        LinkStatus status;
        if (!now.isBefore(expiresAt)) status = LinkStatus.EXPIRED;
        else if (isLimitReached()) status = LinkStatus.LIMIT_REACHED;
        else status = LinkStatus.ACTIVE;

        return new LinkInfo(code, originalUrl, visits, maxVisits, createdAt, expiresAt, status);
    }

    public String getCode() { return code; }
    public String getOriginalUrl() { return originalUrl; }
    public UUID getOwnerId() { return ownerId; }
    public Instant getExpiresAt() { return expiresAt; }

    public enum VisitStatus { OK, LIMIT_REACHED, EXPIRED }

    public record VisitResult(VisitStatus status, String originalUrl) {
        static VisitResult ok(String url) { return new VisitResult(VisitStatus.OK, url); }
        static VisitResult limitReached() { return new VisitResult(VisitStatus.LIMIT_REACHED, null); }
        static VisitResult expired() { return new VisitResult(VisitStatus.EXPIRED, null); }
    }
}