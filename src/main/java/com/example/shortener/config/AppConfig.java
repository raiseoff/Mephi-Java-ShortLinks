package com.example.shortener.config;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.time.Duration;
import java.util.Properties;

public final class AppConfig {

    private final Duration ttl;
    private final long checkIntervalSeconds;
    private final long codeStart;
    private final String domain;

    public AppConfig(Duration ttl, long checkIntervalSeconds, long codeStart, String domain) {
        this.ttl = ttl;
        this.checkIntervalSeconds = checkIntervalSeconds;
        this.codeStart = codeStart;
        this.domain = domain;
    }

    public static AppConfig load() {
        Properties props = new Properties();
        try (InputStream in = AppConfig.class.getResourceAsStream("/application.properties")) {
            if (in == null) {
                throw new IllegalStateException(
                        "application.properties не найден в classpath (src/main/resources)");
            }
            props.load(in);
        } catch (IOException e) {
            throw new UncheckedIOException("Не удалось прочитать application.properties", e);
        }

        Duration ttl = Duration.ofMinutes(
                Long.parseLong(props.getProperty("shortener.ttl.minutes", "1")));
        long checkIntervalSeconds = Long.parseLong(
                props.getProperty("shortener.check.seconds", "60"));
        long codeStart = Long.parseLong(
                props.getProperty("shortener.code.start", "100000"));
        String domain = props.getProperty("shortener.domain", "http://short.local/");

        return new AppConfig(ttl, checkIntervalSeconds, codeStart, domain);
    }

    public Duration ttl() { return ttl; }
    public long checkIntervalSeconds() { return checkIntervalSeconds; }
    public long codeStart() { return codeStart; }
    public String domain() { return domain; }
}