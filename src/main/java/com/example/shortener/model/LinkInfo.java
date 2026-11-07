package com.example.shortener.model;

import java.time.Instant;

public record LinkInfo(String code, String originalUrl, int visits, int maxVisits,
                       Instant createdAt, Instant expiresAt, LinkStatus status) {}