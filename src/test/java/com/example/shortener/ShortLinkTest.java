package com.example.shortener;

import com.example.shortener.model.ShortLink;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class ShortLinkTest {

    private static final UUID OWNER = UUID.randomUUID();
    private static final Instant NOW = Instant.parse("2025-01-01T00:00:00Z");

    @Test
    void tryVisitCountsAndReturnsUrl() {
        ShortLink l = new ShortLink("c", "https://e.com", OWNER, -1, NOW, NOW.plusSeconds(60));
        ShortLink.VisitResult r = l.tryVisit(NOW);
        assertEquals(ShortLink.VisitStatus.OK, r.status());
        assertEquals("https://e.com", r.originalUrl());
        assertEquals(1, l.snapshot(NOW).visits());
    }

    @Test
    void tryVisitBlocksWhenLimitReached() {
        ShortLink l = new ShortLink("c", "https://e.com", OWNER, 1, NOW, NOW.plusSeconds(60));
        assertEquals(ShortLink.VisitStatus.OK, l.tryVisit(NOW).status());
        assertEquals(ShortLink.VisitStatus.LIMIT_REACHED, l.tryVisit(NOW).status());
        assertEquals(1, l.snapshot(NOW).visits(), "visits must not exceed limit");
    }

    @Test
    void tryVisitBlocksWhenExpired() {
        ShortLink l = new ShortLink("c", "https://e.com", OWNER, -1, NOW, NOW);
        assertEquals(ShortLink.VisitStatus.EXPIRED, l.tryVisit(NOW).status());
    }
}