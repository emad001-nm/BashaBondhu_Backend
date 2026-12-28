package com.bashabondhu.common;

import java.time.Duration;
import java.util.Map;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.jsontype.BasicPolymorphicTypeValidator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.Cache;
import org.springframework.cache.annotation.CachingConfigurer;
import org.springframework.cache.interceptor.CacheErrorHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;

@Configuration
public class RedisCacheConfig implements CachingConfigurer {
    private static final Logger log = LoggerFactory.getLogger(RedisCacheConfig.class);

    @Bean
    RedisCacheManager cacheManager(RedisConnectionFactory connectionFactory, ObjectMapper applicationObjectMapper) {
        ObjectMapper redisObjectMapper = applicationObjectMapper.copy();
        redisObjectMapper.findAndRegisterModules();
        redisObjectMapper.activateDefaultTyping(
                BasicPolymorphicTypeValidator.builder()
                        .allowIfSubType("com.bashabondhu.")
                        .allowIfSubType("java.util.")
                        .allowIfSubType("java.time.")
                        .allowIfSubType("java.lang.")
                        .build(),
                ObjectMapper.DefaultTyping.NON_FINAL,
                JsonTypeInfo.As.PROPERTY);

        RedisCacheConfiguration defaults = RedisCacheConfiguration.defaultCacheConfig()
                .entryTtl(Duration.ofSeconds(30))
                .disableCachingNullValues()
                // Cache values have changed across deployments. A versioned prefix
                // keeps old Redis payloads from being deserialized by the new build.
                .computePrefixWith(cacheName -> "bashabondhu:v3:" + cacheName + "::")
                .serializeValuesWith(RedisSerializationContext.SerializationPair.fromSerializer(
                        new GenericJackson2JsonRedisSerializer(redisObjectMapper)));

        Map<String, RedisCacheConfiguration> cachePolicies = Map.ofEntries(
                // These admin views are explicitly evicted by their write paths;
                // a longer fallback TTL avoids repeating cold aggregate reads.
                Map.entry("admin-overview", defaults.entryTtl(Duration.ofMinutes(5))),
                Map.entry("admin-service-list", defaults.entryTtl(Duration.ofMinutes(5))),
                Map.entry("admin-service-categories", defaults.entryTtl(Duration.ofMinutes(30))),
                Map.entry("public-homepage-meta", defaults.entryTtl(Duration.ofMinutes(5))),
                // Popularity and ratings can change without a catalog edit;
                // keep their cached listing responses fresh within three minutes.
                Map.entry("public-service-catalog", defaults.entryTtl(Duration.ofMinutes(3))),
                Map.entry("public-service-details", defaults.entryTtl(Duration.ofMinutes(3))),
                Map.entry("public-categories", defaults.entryTtl(Duration.ofMinutes(30))),
                Map.entry("public-locations", defaults.entryTtl(Duration.ofMinutes(60))),
                Map.entry("public-location-path", defaults.entryTtl(Duration.ofMinutes(60))),
                Map.entry("public-featured-providers", defaults.entryTtl(Duration.ofMinutes(3))),
                Map.entry("public-provider-search", defaults.entryTtl(Duration.ofMinutes(2))),
                Map.entry("public-provider-card", defaults.entryTtl(Duration.ofMinutes(3))),
                Map.entry("public-provider-profile", defaults.entryTtl(Duration.ofMinutes(3))));

        return RedisCacheManager.builder(connectionFactory)
                .cacheDefaults(defaults)
                .withInitialCacheConfigurations(cachePolicies)
                .build();
    }

    /** Redis is an acceleration layer; a cache outage must not take down read APIs. */
    @Bean
    CacheErrorHandler cacheErrorHandler() {
        return new CacheErrorHandler() {
            @Override
            public void handleCacheGetError(RuntimeException exception, Cache cache, Object key) {
                log.warn("Cache read failed for {}. Removing the stale entry and loading the source data: {}",
                        cache.getName(), exception.getClass().getSimpleName());
                // A deserialization failure is usually one stale value. Evict it so
                // the next request can populate a clean entry instead of repeating it.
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
