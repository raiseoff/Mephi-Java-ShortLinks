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

class EndToEndTest {

    private InMemoryLinkRepository repo;
    private InMemoryNotificationService notifications;
    private ShortenerService service;
    private final UUID owner = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        repo = new InMemoryLinkRepository();
        notifications = new InMemoryNotificationService();
        service = new ShortenerService(repo, notifications,
                new SequenceCodeGenerator(1000), Duration.ofHours(1), "http://short.local/");
    }

    @Test
    void fullLifecycleCreateVisitLimitEditDelete() {
        // создать с лимитом 2
        String code = service.create(owner, "https://example.com/page", 2).code();

        // два перехода — OK, третий — блок
        assertEquals(AccessStatus.OK, service.access(code).status());
        assertEquals(AccessStatus.OK, service.access(code).status());
        assertEquals(AccessStatus.LIMIT_REACHED, service.access(code).status());

        // уведомление — ровно один раз
        service.checkAndNotify();
        service.checkAndNotify();
        List<String> msgs = service.drainNotifications(owner);
        assertEquals(1, msgs.size());
        assertTrue(msgs.get(0).contains(code));

        // владелец поднимает лимит — снова OK
        service.editLimit(owner, code, 5);
        assertEquals(AccessStatus.OK, service.access(code).status());

        // удаление — ссылки больше нет
        service.delete(owner, code);
        assertEquals(AccessStatus.NOT_FOUND, service.access(code).status());
    }

    @Test
    void multiUserIsolation() {
        UUID bob = UUID.randomUUID();
        String aCode = service.create(owner, "https://a.com", null).code();
        String bCode = service.create(bob, "https://b.com", null).code();

        assertEquals(1, service.list(owner).size());
        assertEquals(1, service.list(bob).size());
        assertEquals("https://a.com", service.list(owner).get(0).originalUrl());

        // чужой не может удалить
        assertThrows(IllegalArgumentException.class, () -> service.delete(bob, aCode));
        // счётчики не перепутываются
        service.access(aCode);
        service.access(bCode);
        assertEquals(1, service.list(owner).get(0).visits());
        assertEquals(1, service.list(bob).get(0).visits());
    }
}