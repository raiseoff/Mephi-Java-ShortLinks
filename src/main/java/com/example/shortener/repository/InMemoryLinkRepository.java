package com.example.shortener.repository;

import com.example.shortener.model.ShortLink;

import java.util.*;

public class InMemoryLinkRepository implements LinkRepository {
    private final Map<String, ShortLink> links = new HashMap<>();
    private final Map<UUID, Set<String>> ownerIndex = new HashMap<>();

    @Override
    public void save(ShortLink link) {
        links.put(link.getCode(), link);
        ownerIndex.computeIfAbsent(link.getOwnerId(), k -> new HashSet<>())
                .add(link.getCode());
    }

    @Override
    public Optional<ShortLink> findByCode(String code) {
        return Optional.ofNullable(links.get(code));
    }

    @Override
    public List<ShortLink> findByOwner(UUID ownerId) {
        Set<String> codes = ownerIndex.get(ownerId);
        if (codes == null) return List.of();
        List<ShortLink> result = new ArrayList<>();
        for (String code : codes) {
            ShortLink link = links.get(code);
            if (link != null) result.add(link);
        }
        return result;
    }

    @Override
    public boolean remove(String code) {
        ShortLink removed = links.remove(code);
        if (removed == null) return false;
        Set<String> ownerSet = ownerIndex.get(removed.getOwnerId());
        if (ownerSet != null) ownerSet.remove(code);
        return true;
    }

    @Override
    public boolean exists(String code) {
        return links.containsKey(code);
    }

    @Override
    public Collection<ShortLink> findAll() {
        // Снимок — чтобы можно было безопасно удалять во время итерации в checkAndNotify
        return new ArrayList<>(links.values());
    }
}