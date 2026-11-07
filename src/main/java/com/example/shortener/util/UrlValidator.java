package com.example.shortener.util;

import java.net.URI;
import java.net.URISyntaxException;

public final class UrlValidator {
    private UrlValidator() {}

    public static void validate(String url) {
        try {
            URI uri = new URI(url);
            String scheme = uri.getScheme();
            if (scheme == null
                    || !(scheme.equalsIgnoreCase("http") || scheme.equalsIgnoreCase("https"))
                    || uri.getHost() == null) {
                throw new IllegalArgumentException("URL должен быть абсолютным http/https адресом");
            }
        } catch (URISyntaxException e) {
            throw new IllegalArgumentException("Некорректный URL: " + url);
        }
    }
}