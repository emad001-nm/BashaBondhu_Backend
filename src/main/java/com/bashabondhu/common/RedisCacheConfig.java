package com.bashabondhu.common;

import com.bashabondhu.admin.api.AdminOverviewView;
import com.bashabondhu.catalog.api.CatalogListingView;
import com.bashabondhu.catalog.api.ManagedServiceView;
import com.bashabondhu.catalog.api.ServiceCategoryView;
import com.bashabondhu.catalog.api.ServiceDetailsView;
import com.bashabondhu.location.api.LocationBrowseView;
import com.bashabondhu.provider.api.ProviderPublicProfileView;
import com.bashabondhu.provider.api.PublicProviderView;
import com.bashabondhu.publicapi.PublicHomepageService.HomepageMetaView;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.jsontype.BasicPolymorphicTypeValidator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.CachingConfigurer;
import org.springframework.cache.interceptor.CacheErrorHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import org.springframework.data.redis.serializer.RedisSerializer;
import org.springframework.data.redis.serializer.SerializationException;

import java.time.Duration;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentHashMap;

@Configuration
public class RedisCacheConfig implements CachingConfigurer {
    private static final Logger log = LoggerFactory.getLogger(RedisCacheConfig.class);
    private static final String CACHE_PREFIX = "bashabondhu:v6:";
    private static final int L1_MAX_ENTRIES_PER_CACHE = 500;

    /**
     * Serializable envelope for Spring Data {@link Page} values because
     * {@link PageImpl} has no default Jackson 2 creator and is rejected by
     * strict polymorphic typing.
     */
    public record CachedPage<T>(List<T> content, int pageNumber, int pageSize, long totalElements) {}

    @Bean
    CacheManager cacheManager(RedisConnectionFactory connectionFactory, ObjectMapper applicationObjectMapper) {
        // Dedicated clean mapper for typed serializers (no @class bloat, works natively with Java records).
        ObjectMapper typedMapper = applicationObjectMapper.copy();
        typedMapper.findAndRegisterModules();

        // Fallback generic mapper only for any future unconfigured cache names.
        ObjectMapper fallbackMapper = typedMapper.copy();
        fallbackMapper.activateDefaultTyping(
                BasicPolymorphicTypeValidator.builder()
                        .allowIfSubType("com.bashabondhu.")
                        .allowIfSubType("java.util.")
                        .allowIfSubType("java.time.")
                        .build(),
                ObjectMapper.DefaultTyping.NON_FINAL,
                JsonTypeInfo.As.PROPERTY);

        RedisCacheConfiguration defaults = RedisCacheConfiguration.defaultCacheConfig()
                .entryTtl(Duration.ofSeconds(30))
                .disableCachingNullValues()
                .computePrefixWith(cacheName -> CACHE_PREFIX + cacheName + "::")
                .serializeValuesWith(RedisSerializationContext.SerializationPair.fromSerializer(
                        new GenericJackson2JsonRedisSerializer(fallbackMapper)));

        Map<String, RedisCacheConfiguration> cachePolicies = Map.ofEntries(
                Map.entry("admin-overview", typedCache(defaults, Duration.ofMinutes(5), typedMapper, AdminOverviewView.class)),
                Map.entry("admin-service-list", pageCache(defaults, Duration.ofMinutes(5), typedMapper, ManagedServiceView.class)),
                Map.entry("admin-service-categories", listCache(defaults, Duration.ofMinutes(30), typedMapper, ServiceCategoryView.class)),
                Map.entry("public-homepage-meta", typedCache(defaults, Duration.ofMinutes(5), typedMapper, HomepageMetaView.class)),
                Map.entry("public-service-catalog", pageCache(defaults, Duration.ofMinutes(3), typedMapper, CatalogListingView.class)),
                Map.entry("public-service-details", typedCache(defaults, Duration.ofMinutes(3), typedMapper, ServiceDetailsView.class)),
                Map.entry("public-categories", listCache(defaults, Duration.ofMinutes(30), typedMapper, ServiceCategoryView.class)),
                Map.entry("public-locations", listCache(defaults, Duration.ofMinutes(60), typedMapper, LocationBrowseView.class)),
                Map.entry("public-location-path", listCache(defaults, Duration.ofMinutes(60), typedMapper, LocationBrowseView.class)),
                Map.entry("public-featured-providers", listCache(defaults, Duration.ofMinutes(3), typedMapper, PublicProviderView.class)),
                Map.entry("public-provider-search", pageCache(defaults, Duration.ofMinutes(2), typedMapper, PublicProviderView.class)),
                Map.entry("public-provider-card", typedCache(defaults, Duration.ofMinutes(3), typedMapper, PublicProviderView.class)),
                Map.entry("public-provider-profile", typedCache(defaults, Duration.ofMinutes(3), typedMapper, ProviderPublicProfileView.class)));

        RedisCacheManager redisManager = RedisCacheManager.builder(connectionFactory)
                .cacheDefaults(defaults)
                .withInitialCacheConfigurations(cachePolicies)
                .build();

        // Short L1 JVM RAM TTLs eliminate even remote Redis network RTTs on hot reads (Amazon/Daraz L1+L2 pattern).
        Map<String, Duration> l1Ttls = Map.ofEntries(
                Map.entry("public-locations", Duration.ofMinutes(10)),
                Map.entry("public-location-path", Duration.ofMinutes(10)),
                Map.entry("public-categories", Duration.ofMinutes(5)),
                Map.entry("admin-service-categories", Duration.ofMinutes(5)),
                Map.entry("public-homepage-meta", Duration.ofSeconds(60)),
                Map.entry("public-service-catalog", Duration.ofSeconds(45)),
                Map.entry("public-service-details", Duration.ofSeconds(45)),
                Map.entry("public-featured-providers", Duration.ofSeconds(45)),
                Map.entry("public-provider-search", Duration.ofSeconds(30)),
                Map.entry("public-provider-card", Duration.ofSeconds(45)),
                Map.entry("public-provider-profile", Duration.ofSeconds(45)),
                Map.entry("admin-overview", Duration.ofSeconds(30)),
                Map.entry("admin-service-list", Duration.ofSeconds(45)));

        return new TwoLevelCacheManager(redisManager, l1Ttls, Duration.ofSeconds(20));
    }

    /** L1 in-memory JVM cache in front of L2 Redis; evict/clear operate on both levels. */
    static final class TwoLevelCacheManager implements CacheManager {
        private final RedisCacheManager delegate;
        private final Map<String, Duration> l1Ttls;
        private final Duration defaultL1Ttl;
        private final ConcurrentHashMap<String, Cache> caches = new ConcurrentHashMap<>();

        TwoLevelCacheManager(RedisCacheManager delegate, Map<String, Duration> l1Ttls, Duration defaultL1Ttl) {
            this.delegate = delegate;
            this.l1Ttls = l1Ttls;
            this.defaultL1Ttl = defaultL1Ttl;
        }

        @Override
        public Cache getCache(String name) {
            return caches.computeIfAbsent(name, key -> {
                Cache redis = delegate.getCache(key);
                if (redis == null) return null;
                return new TwoLevelCache(key, redis, l1Ttls.getOrDefault(key, defaultL1Ttl));
            });
        }

        @Override
        public Collection<String> getCacheNames() {
            return delegate.getCacheNames();
        }
    }

    static final class TwoLevelCache implements Cache {
        private record L1Entry(Object value, long expiresAtNanos) {
            boolean alive(long nowNanos) { return expiresAtNanos > nowNanos; }
        }

        private final String name;
        private final Cache l2;
        private final long ttlNanos;
        private final ConcurrentHashMap<Object, L1Entry> l1 = new ConcurrentHashMap<>();

        TwoLevelCache(String name, Cache l2, Duration ttl) {
            this.name = name;
            this.l2 = l2;
            this.ttlNanos = ttl.toNanos();
        }

        @Override public String getName() { return name; }
        @Override public Object getNativeCache() { return l2.getNativeCache(); }

        @Override
        public ValueWrapper get(Object key) {
            long now = System.nanoTime();
            L1Entry hit = l1.get(key);
            if (hit != null) {
                if (hit.alive(now)) return () -> hit.value();
                l1.remove(key, hit);
            }
            ValueWrapper remote = l2.get(key);
            if (remote != null && remote.get() != null) {
                putL1(key, remote.get());
            }
            return remote;
        }

        @Override
        @SuppressWarnings("unchecked")
        public <T> T get(Object key, Class<T> type) {
            ValueWrapper wrapper = get(key);
            if (wrapper == null) return null;
            Object value = wrapper.get();
            if (value == null) return null;
            if (type != null && !type.isInstance(value)) {
                throw new IllegalStateException("Cached value is not of required type [" + type.getName() + "]: " + value);
            }
            return (T) value;
        }

        @Override
        @SuppressWarnings("unchecked")
        public <T> T get(Object key, Callable<T> valueLoader) {
            ValueWrapper existing = get(key);
            if (existing != null) return (T) existing.get();
            try {
                T value = valueLoader.call();
                if (value != null) put(key, value);
                return value;
            } catch (Exception ex) {
                throw new ValueRetrievalException(key, valueLoader, ex);
            }
        }

        @Override
        public void put(Object key, Object value) {
            if (value != null) putL1(key, value);
            l2.put(key, value);
        }

        @Override
        public void evict(Object key) {
            l1.remove(key);
            l2.evict(key);
        }

        @Override
        public void clear() {
            l1.clear();
            l2.clear();
        }

        private void putL1(Object key, Object value) {
            if (l1.size() >= L1_MAX_ENTRIES_PER_CACHE) {
                long now = System.nanoTime();
                l1.entrySet().removeIf(entry -> !entry.getValue().alive(now));
                if (l1.size() >= L1_MAX_ENTRIES_PER_CACHE) {
                    l1.clear();
                }
            }
            l1.put(key, new L1Entry(value, System.nanoTime() + ttlNanos));
        }
    }

    private static RedisCacheConfiguration typedCache(RedisCacheConfiguration base, Duration ttl,
                                                      ObjectMapper mapper, Class<?> type) {
        return base.entryTtl(ttl)
                .serializeValuesWith(RedisSerializationContext.SerializationPair.fromSerializer(
                        javaTypeSerializer(mapper, mapper.getTypeFactory().constructType(type))));
    }

    private static RedisCacheConfiguration listCache(RedisCacheConfiguration base, Duration ttl,
                                                     ObjectMapper mapper, Class<?> elementType) {
        JavaType listType = mapper.getTypeFactory().constructCollectionType(List.class, elementType);
        return base.entryTtl(ttl)
                .serializeValuesWith(RedisSerializationContext.SerializationPair.fromSerializer(
                        javaTypeSerializer(mapper, listType)));
    }

    private static RedisCacheConfiguration pageCache(RedisCacheConfiguration base, Duration ttl,
                                                     ObjectMapper mapper, Class<?> elementType) {
        JavaType pageType = mapper.getTypeFactory().constructParametricType(CachedPage.class, elementType);
        RedisSerializer<Object> serializer = new RedisSerializer<>() {
            @Override
            public byte[] serialize(Object value) throws SerializationException {
                if (value == null) return null;
                if (!(value instanceof Page<?> page)) {
                    throw new SerializationException("Expected Page for Redis page cache, got " + value.getClass().getName());
                }
                List<?> content = page.getContent();
                int pageNumber = page.getPageable().isPaged() ? page.getPageable().getPageNumber() : 0;
                int pageSize = page.getPageable().isPaged()
                        ? Math.max(1, page.getPageable().getPageSize())
                        : Math.max(1, content.size());
                CachedPage<?> envelope = new CachedPage<>(content, pageNumber, pageSize, page.getTotalElements());
                try {
                    return mapper.writeValueAsBytes(envelope);
                } catch (Exception ex) {
                    throw new SerializationException("Could not serialize cached page: " + ex.getMessage(), ex);
                }
            }

            @Override
            public Object deserialize(byte[] bytes) throws SerializationException {
                if (bytes == null || bytes.length == 0) return null;
                try {
                    CachedPage<?> envelope = mapper.readValue(bytes, pageType);
                    List<?> content = envelope.content() == null ? List.of() : envelope.content();
                    return new PageImpl<>(
                            content,
                            PageRequest.of(Math.max(0, envelope.pageNumber()), Math.max(1, envelope.pageSize())),
                            Math.max(0L, envelope.totalElements()));
                } catch (Exception ex) {
                    throw new SerializationException("Could not deserialize cached page: " + ex.getMessage(), ex);
                }
            }
        };
        return base.entryTtl(ttl)
                .serializeValuesWith(RedisSerializationContext.SerializationPair.fromSerializer(serializer));
    }

    private static RedisSerializer<Object> javaTypeSerializer(ObjectMapper mapper, JavaType javaType) {
        return new RedisSerializer<>() {
            @Override
            public byte[] serialize(Object value) throws SerializationException {
                if (value == null) return null;
                try {
                    return mapper.writeValueAsBytes(value);
                } catch (Exception ex) {
                    throw new SerializationException("Could not serialize cached value: " + ex.getMessage(), ex);
                }
            }

            @Override
            public Object deserialize(byte[] bytes) throws SerializationException {
                if (bytes == null || bytes.length == 0) return null;
                try {
                    return mapper.readValue(bytes, javaType);
                } catch (Exception ex) {
                    throw new SerializationException("Could not deserialize cached value: " + ex.getMessage(), ex);
                }
            }
        };
    }

    /** Redis is an acceleration layer; a cache outage must not take down read APIs. */
    @Bean
    CacheErrorHandler cacheErrorHandler() {
        return new CacheErrorHandler() {
            @Override
            public void handleCacheGetError(RuntimeException exception, Cache cache, Object key) {
                log.warn("Cache read failed for {}. Removing the stale entry and loading the source data: {}",
                        cache.getName(), exception.getClass().getSimpleName());
                try {
                    cache.evict(key);
                } catch (RuntimeException evictionException) {
                    log.warn("Could not evict the failed cache entry from {}: {}",
                            cache.getName(), evictionException.getClass().getSimpleName());
                }
            }

            @Override
            public void handleCachePutError(RuntimeException exception, Cache cache, Object key, Object value) {
                log.warn("Cache write failed for {}. Returning the database result.", cache.getName(), exception);
            }

            @Override
            public void handleCacheEvictError(RuntimeException exception, Cache cache, Object key) {
                log.warn("Cache eviction failed for {}.", cache.getName(), exception);
            }

            @Override
            public void handleCacheClearError(RuntimeException exception, Cache cache) {
                log.warn("Cache clear failed for {}.", cache.getName(), exception);
            }
        };
    }

    @Override
    public CacheErrorHandler errorHandler() {
        return cacheErrorHandler();
    }
}
