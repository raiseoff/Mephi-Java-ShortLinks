package com.example.shortener.util;

public final class CodeNormalizer {
    private CodeNormalizer() {}

    public static String normalize(String input) {
        String value = input.trim();
        if (value.startsWith("http://") || value.startsWith("https://")) {
            int slash = value.lastIndexOf('/');
            if (slash >= 0 && slash < value.length() - 1) {
                value = value.substring(slash + 1);
            }
        }
        if (value.isEmpty()) throw new IllegalArgumentException("Пустой код ссылки");
        return value;
    }
}