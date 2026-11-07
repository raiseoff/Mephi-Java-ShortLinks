package com.example.shortener.model;

import java.time.Instant;

public record CreatedLink(String code, Instant expiresAt) {}