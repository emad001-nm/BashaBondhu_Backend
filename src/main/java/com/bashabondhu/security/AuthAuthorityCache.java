package com.bashabondhu.security;

import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Short-lived, bounded in-process cache for active user authorities.
 * Avoids 2-3 MySQL round trips on every authenticated dashboard API request.
 */
@Component
public class AuthAuthorityCache {
    private static final int MAX_ENTRIES = 1000;
    // Keep account suspension and permission revocation propagation bounded to five seconds.
    private static final long TTL_MILLIS = 5_000L;

    public record CachedPrincipal(boolean active, int tokenVersion,
                                  Set<SimpleGrantedAuthority> authorities, long expiresAtMillis) {}

    private final Map<UUID, CachedPrincipal> entries = Collections.synchronizedMap(
            new LinkedHashMap<>(128, 0.75f, true) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<UUID, CachedPrincipal> eldest) {
                    return size() > MAX_ENTRIES;
                }
            });

    public CachedPrincipal get(UUID userId) {
        CachedPrincipal cached = entries.get(userId);
        if (cached == null) return null;
        if (Instant.now().toEpochMilli() > cached.expiresAtMillis()) {
            entries.remove(userId);
            return null;
        }
        return cached;
    }

    public void put(UUID userId, boolean active, int tokenVersion, Set<SimpleGrantedAuthority> authorities) {
        entries.put(userId, new CachedPrincipal(active, tokenVersion,
                Set.copyOf(List.copyOf(authorities)),
                Instant.now().toEpochMilli() + TTL_MILLIS));
    }

    public void evict(UUID userId) {
        if (userId != null) entries.remove(userId);
    }

    public void clear() {
        entries.clear();
    }
}
