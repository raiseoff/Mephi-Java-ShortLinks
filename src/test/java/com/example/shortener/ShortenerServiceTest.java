package com.example.shortener;

import com.example.shortener.model.*;
import com.example.shortener.notification.InMemoryNotificationService;
import com.example.shortener.repository.InMemoryLinkRepository;
import com.example.shortener.service.ShortenerService;
import com.example.shortener.util.SequenceCodeGenerator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class ShortenerServiceTest {

    private static final String DOMAIN = "http://short.local/";
    private final UUID alice = UUID.randomUUID();
    private final UUID bob = UUID.randomUUID();

    private InMemoryLinkRepository repo;
    private InMemoryNotificationService notifications;
    private ShortenerService service;

    @BeforeEach
    void setUp() {
        repo = new InMemoryLinkRepository();
        notifications = new InMemoryNotificationService();
        service = new ShortenerService(repo, notifications,
                new SequenceCodeGenerator(1000), Duration.ofHours(1), DOMAIN);
    }

    @Test
    void createReturnsUniqueCodeAndRejectsBadInput() {
        String c1 = service.create(alice, "https://example.com", null).code();
        String c2 = service.create(alice, "https://example.org", null).code();
        assertNotEquals(c1, c2);

        assertThrows(IllegalArgumentException.class,
                () -> service.create(alice, "not-a-url", null));
        assertThrows(IllegalArgumentException.class,
                () -> service.create(alice, "https://example.com", 0));
    }

    @Test
    void accessReturnsOkForCodeAndFullUrlAndNotFoundForUnknown() {
        String code = service.create(alice, "https://example.com", null).code();

        assertEquals(AccessStatus.OK, service.access(code).status());
        assertEquals(AccessStatus.OK, service.access(DOMAIN + code).status());
        assertEquals(AccessStatus.NOT_FOUND, service.access("nope").status());
    }

    @Test
    void editLimitIsOwnerOnlyAndValidated() {
        String code = service.create(alice, "https://example.com", 5).code();

        service.editLimit(alice, code, 10);
        assertEquals(10, service.list(alice).get(0).maxVisits());

        assertThrows(IllegalArgumentException.class, () -> service.editLimit(bob, code, 20));
        assertThrows(IllegalArgumentException.class, () -> service.editLimit(alice, code, 0));
    }

    @Test
    void deleteIsOwnerOnly() {
        String code = service.create(alice, "https://example.com", null).code();

        assertThrows(IllegalArgumentException.class, () -> service.delete(bob, code));
        assertTrue(repo.exists(code));

        service.delete(alice, code);
        assertFalse(repo.exists(code));
    }

    @Test
    void checkAndNotifyFiresLimitOnceAndRemovesExpired() throws InterruptedException {
        // лимит
        String code = service.create(alice, "https://example.com", 1).code();
        service.access(code);
        service.checkAndNotify();
        service.checkAndNotify();
        assertEquals(1, notifications.drain(alice).size());

        // истечение
        ShortenerService shortTtl = new ShortenerService(
                repo, notifications, new SequenceCodeGenerator(2000),
                Duration.ofMillis(5), DOMAIN);
        String expiring = shortTtl.create(alice, "https://e.com", null).code();
        Thread.sleep(30);
        shortTtl.checkAndNotify();

        assertFalse(repo.exists(expiring));
        List<String> msgs = notifications.drain(alice);
        assertEquals(1, msgs.size());
        assertTrue(msgs.get(0).contains(expiring));
    }
}