package com.example.shortener;

import com.example.shortener.util.*;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class CoreTest {

    @Test
    void base62EncodesKnownValues() {
        assertEquals("0", Base62.encode(0));
        assertEquals("A", Base62.encode(10));
        assertEquals("z", Base62.encode(61));
        assertEquals("10", Base62.encode(62));
    }

    @Test
    void urlValidatorAcceptsHttpAndRejectsOthers() {
        assertDoesNotThrow(() -> UrlValidator.validate("https://example.com/a?b=1"));
        assertThrows(IllegalArgumentException.class, () -> UrlValidator.validate("ftp://x.com"));
        assertThrows(IllegalArgumentException.class, () -> UrlValidator.validate("not-a-url"));
    }

    @Test
    void codeNormalizerExtractsCodeFromShortUrl() {
        assertEquals("abc123", CodeNormalizer.normalize("  abc123  "));
        assertEquals("abc123", CodeNormalizer.normalize("http://short.local/abc123"));
        assertThrows(IllegalArgumentException.class, () -> CodeNormalizer.normalize(""));
    }

    @Test
    void sequenceGeneratorProducesUniqueCodes() {
        SequenceCodeGenerator gen = new SequenceCodeGenerator(0);
        Set<String> seen = new HashSet<>();
        for (int i = 0; i < 500; i++) {
            assertTrue(seen.add(gen.next()), "duplicate code");
        }
    }
}