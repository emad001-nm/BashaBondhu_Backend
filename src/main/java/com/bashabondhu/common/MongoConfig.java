package com.bashabondhu.common;

import org.bson.types.Decimal128;
import org.bson.UuidRepresentation;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.mongodb.autoconfigure.MongoClientSettingsBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.convert.converter.Converter;
import org.springframework.data.convert.ReadingConverter;
import org.springframework.data.convert.WritingConverter;
import org.springframework.data.mongodb.MongoDatabaseFactory;
import org.springframework.data.mongodb.MongoTransactionManager;
import org.springframework.data.mongodb.core.convert.MongoCustomConversions;
import org.springframework.data.mongodb.repository.config.EnableMongoRepositories;

import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * MongoDB configuration for BashaBondhu.
 * Uses exact Decimal128 conversions for monetary fields and enables
 * MongoTransactionManager when running on a Replica Set or MongoDB Atlas.
 */
@Configuration
@EnableMongoRepositories(basePackages = {
        "com.bashabondhu.settings.persistence",
        "com.bashabondhu.location.persistence",
        "com.bashabondhu.promotion.persistence",
        "com.bashabondhu.commission.persistence",
        "com.bashabondhu.servicearea.persistence",
        "com.bashabondhu.warranty.persistence",
        "com.bashabondhu.payout.persistence",
        "com.bashabondhu.auth.persistence",
        "com.bashabondhu.access.persistence",
        "com.bashabondhu.admin.persistence",
        "com.bashabondhu.catalog.persistence",
        "com.bashabondhu.provider.persistence",
        "com.bashabondhu.booking.persistence",
        "com.bashabondhu.quotation.persistence",
        "com.bashabondhu.payment.persistence",
        "com.bashabondhu.refund.persistence",
        "com.bashabondhu.review.persistence",
        "com.bashabondhu.dispute.persistence",
        "com.bashabondhu.notification.persistence",
        "com.bashabondhu.support.persistence"
})
public class MongoConfig {
    /**
     * Keep warm pooled TLS connections open to MongoDB Atlas so first-byte reads
     * stay snappy under bursty homepage/catalog traffic without handshake stalls.
     */
    @Bean
    MongoClientSettingsBuilderCustomizer mongoPoolCustomizer() {
        return builder -> builder
                .uuidRepresentation(UuidRepresentation.STANDARD)
                .applyToConnectionPoolSettings(pool -> pool
                        .minSize(2)
                        .maxSize(30)
                        .maxWaitTime(5, TimeUnit.SECONDS)
                        .maxConnectionIdleTime(60, TimeUnit.SECONDS))
                .applyToSocketSettings(socket -> socket
                        .connectTimeout(5, TimeUnit.SECONDS)
                        .readTimeout(10, TimeUnit.SECONDS))
                .retryReads(true)
                .retryWrites(true);
    }

    @Bean
    MongoCustomConversions mongoCustomConversions() {
        return new MongoCustomConversions(List.of(
                new BigDecimalToDecimal128Converter(),
                new Decimal128ToBigDecimalConverter()
        ));
    }

    /**
     * Enabled via MONGODB_TRANSACTIONS_ENABLED=true (default in prod).
     * Requires MongoDB Atlas or a Replica Set; keep false for local standalone mongod.
     */
    @Bean
    @ConditionalOnProperty(name = "app.mongodb.transactions-enabled", havingValue = "true")
    MongoTransactionManager transactionManager(MongoDatabaseFactory dbFactory) {
        return new MongoTransactionManager(dbFactory);
    }

    @WritingConverter
    static class BigDecimalToDecimal128Converter implements Converter<BigDecimal, Decimal128> {
        @Override
        public Decimal128 convert(BigDecimal source) {
            return new Decimal128(source);
        }
    }

    @ReadingConverter
    static class Decimal128ToBigDecimalConverter implements Converter<Decimal128, BigDecimal> {
        @Override
        public BigDecimal convert(Decimal128 source) {
            return source.bigDecimalValue();
        }
    }
}
