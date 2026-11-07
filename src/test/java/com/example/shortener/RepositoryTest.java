package com.example.shortener;

import com.example.shortener.model.ShortLink;
import com.example.shortener.repository.InMemoryLinkRepository;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class RepositoryTest {

    private static final Instant NOW = Instant.now();
    private final UUID alice = UUID.randomUUID();
    private final UUID bob = UUID.randomUUID();

    private ShortLink link(String code, UUID owner) {
        return new ShortLink(code, "https://e.com/" + code, owner, -1, NOW, NOW.plusSeconds(60));
    }

    @Test
    void saveFindAndIsolateByOwner() {
        InMemoryLinkRepository repo = new InMemoryLinkRepository();
        repo.save(link("a1", alice));
        repo.save(link("a2", alice));
        repo.save(link("b1", bob));

        assertTrue(repo.findByCode("a1").isPresent());
        assertEquals(2, repo.findByOwner(alice).size());
        assertEquals(1, repo.findByOwner(bob).size());
    }

    @Test
    void removeClearsBothMaps() {
        InMemoryLinkRepository repo = new InMemoryLinkRepository();
        repo.save(link("x", alice));

        assertTrue(repo.remove("x"));
        assertFalse(repo.exists("x"));
        assertTrue(repo.findByOwner(alice).isEmpty());
        assertFalse(repo.remove("ghost"));
    }
}