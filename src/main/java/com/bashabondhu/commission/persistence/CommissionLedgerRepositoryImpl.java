package com.bashabondhu.commission.persistence;

import com.bashabondhu.commission.domain.CommissionLedgerEntry;
import org.bson.types.Decimal128;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Repository
public class CommissionLedgerRepositoryImpl implements CommissionLedgerRepositoryCustom {
    private final MongoTemplate mongo;

    public CommissionLedgerRepositoryImpl(MongoTemplate mongo) {
        this.mongo = mongo;
    }

    @Override
    public BigDecimal sumGross(String currency, Instant from, Instant to) {
        return sumRange(currency, from, to, "gross_amount");
    }

    @Override
    public BigDecimal sumCommission(String currency, Instant from, Instant to) {
        return sumRange(currency, from, to, "commission_amount");
    }

    @Override
    public BigDecimal sumProviderEarnings(String currency, Instant from, Instant to) {
        return sumRange(currency, from, to, "provider_earnings");
    }

    @Override
    public BigDecimal providerEarnings(UUID providerId, String currency) {
        Aggregation agg = Aggregation.newAggregation(
                Aggregation.match(Criteria.where("provider_id").is(providerId).and("currency").is(currency)),
                Aggregation.group().sum("provider_earnings").as("total"));
        return extractTotal(agg);
    }

    private BigDecimal sumRange(String currency, Instant from, Instant to, String field) {
        Aggregation agg = Aggregation.newAggregation(
                Aggregation.match(Criteria.where("currency").is(currency)
                        .and("recorded_at").gte(from).lt(to)),
                Aggregation.group().sum(field).as("total"));
        return extractTotal(agg);
    }

    private BigDecimal extractTotal(Aggregation agg) {
        var result = mongo.aggregate(agg, CommissionLedgerEntry.class, org.bson.Document.class)
                .getUniqueMappedResult();
        if (result == null) return BigDecimal.ZERO;
        Object total = result.get("total");
        if (total instanceof Decimal128 d) return d.bigDecimalValue();
        if (total instanceof BigDecimal b) return b;
        if (total instanceof Number n) return BigDecimal.valueOf(n.doubleValue());
        return BigDecimal.ZERO;
    }
}
