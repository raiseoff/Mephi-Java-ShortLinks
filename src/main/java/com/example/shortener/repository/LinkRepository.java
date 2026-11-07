package com.example.shortener.repository;

import com.example.shortener.model.ShortLink;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LinkRepository {
    void save(ShortLink link);
    Optional<ShortLink> findByCode(String code);
    List<ShortLink> findByOwner(UUID ownerId);
    boolean remove(String code);
    boolean exists(String code);
    Collection<ShortLink> findAll();
}