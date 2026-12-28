package com.bashabondhu.payout.persistence;

import com.bashabondhu.payout.domain.PayoutRequest;
import com.bashabondhu.payout.domain.PayoutStatus;
import org.bson.types.Decimal128;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.UUID;

@Repository
public class PayoutRepositoryImpl implements PayoutRepositoryCustom {
    private final MongoTemplate mongo;

    public PayoutRepositoryImpl(MongoTemplate mongo) {
        this.mongo = mongo;
    }

    @Override
    public BigDecimal sumForProvider(UUID providerId, String currency, Collection<PayoutStatus> statuses) {
        Aggregation agg = Aggregation.newAggregation(
                Aggregation.match(Criteria.where("provider_id").is(providerId)
                        .and("currency").is(currency)
                        .and("status").in(statuses)),
                Aggregation.group().sum("amount").as("total"));
        var result = mongo.aggregate(agg, PayoutRequest.class, org.bson.Document.class).getUniqueMappedResult();
        if (result == null) return BigDecimal.ZERO;
        Object total = result.get("total");
        if (total instanceof Decimal128 d) return d.bigDecimalValue();
        if (total instanceof BigDecimal b) return b;
        if (total instanceof Number n) return BigDecimal.valueOf(n.doubleValue());
        return BigDecimal.ZERO;
    }
}
