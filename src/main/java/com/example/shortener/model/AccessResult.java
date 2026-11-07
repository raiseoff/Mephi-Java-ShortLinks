package com.example.shortener.model;

public record AccessResult(AccessStatus status, String originalUrl) {
    public static AccessResult ok(String url) { return new AccessResult(AccessStatus.OK, url); }
    public static AccessResult notFound()      { return new AccessResult(AccessStatus.NOT_FOUND, null); }
    public static AccessResult expired()       { return new AccessResult(AccessStatus.EXPIRED, null); }
    public static AccessResult limitReached()  { return new AccessResult(AccessStatus.LIMIT_REACHED, null); }
}