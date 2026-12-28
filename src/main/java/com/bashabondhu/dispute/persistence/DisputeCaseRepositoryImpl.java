package com.bashabondhu.dispute.persistence;

import com.bashabondhu.dispute.domain.DisputeCase;
import com.bashabondhu.dispute.domain.DisputeKind;
import com.bashabondhu.dispute.domain.DisputeStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.support.PageableExecutionUtils;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

@Repository
public class DisputeCaseRepositoryImpl implements DisputeCaseRepositoryCustom {
    private final MongoTemplate mongo;

    public DisputeCaseRepositoryImpl(MongoTemplate mongo) {
        this.mongo = mongo;
    }

    @Override
    public Page<DisputeCase> search(String query, DisputeStatus status, DisputeKind kind, Pageable pageable) {
        List<Criteria> filters = new ArrayList<>();
        if (query != null && !query.isBlank()) {
            String escaped = Pattern.quote(query.trim());
            filters.add(new Criteria().orOperator(
                    Criteria.where("case_reference").regex(escaped, "i"),
                    Criteria.where("category").regex(escaped, "i"),
                    Criteria.where("description").regex(escaped, "i")));
        }
        if (status != null) filters.add(Criteria.where("status").is(status));
        if (kind != null) filters.add(Criteria.where("case_kind").is(kind));
        Query mongoQuery = new Query();
        if (!filters.isEmpty()) mongoQuery.addCriteria(new Criteria().andOperator(filters));
        long total = mongo.count(mongoQuery, DisputeCase.class);
        mongoQuery.with(pageable);
        List<DisputeCase> rows = mongo.find(mongoQuery, DisputeCase.class);
        return PageableExecutionUtils.getPage(rows, pageable, () -> total);
    }
}
