package com.bashabondhu.refund.persistence;

import com.bashabondhu.refund.domain.RefundRequest;
import com.bashabondhu.refund.domain.RefundStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.support.PageableExecutionUtils;
import org.springframework.stereotype.Repository;

import java.util.*;
import java.util.regex.Pattern;

@Repository
public class RefundRequestRepositoryImpl implements RefundRequestRepositoryCustom {
    private final MongoTemplate mongo;

    public RefundRequestRepositoryImpl(MongoTemplate mongo) {
        this.mongo = mongo;
    }

    @Override
    public Page<RefundRequest> search(String query, Set<UUID> userIds, RefundStatus status, Pageable pageable) {
        List<Criteria> filters = new ArrayList<>();
        if (query != null && !query.isBlank()) {
            List<Criteria> ors = new ArrayList<>();
            ors.add(Criteria.where("refund_reference").regex(Pattern.quote(query.trim()), "i"));
            if (userIds != null && !userIds.isEmpty()) {
                ors.add(Criteria.where("requested_by").in(userIds));
                ors.add(Criteria.where("provider_id").in(userIds));
            }
            filters.add(new Criteria().orOperator(ors));
        }
        if (status != null) filters.add(Criteria.where("status").is(status));
        Query mongoQuery = new Query();
        if (!filters.isEmpty()) mongoQuery.addCriteria(new Criteria().andOperator(filters));
        long total = mongo.count(mongoQuery, RefundRequest.class);
        mongoQuery.with(pageable);
        List<RefundRequest> rows = mongo.find(mongoQuery, RefundRequest.class);
        return PageableExecutionUtils.getPage(rows, pageable, () -> total);
    }
}
