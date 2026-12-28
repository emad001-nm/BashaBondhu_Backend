package com.bashabondhu.support.persistence;

import com.bashabondhu.support.domain.SupportTicket;
import com.bashabondhu.support.domain.SupportTicketStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.support.PageableExecutionUtils;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;

@Repository
public class SupportTicketRepositoryImpl implements SupportTicketRepositoryCustom {
    private final MongoTemplate mongo;

    public SupportTicketRepositoryImpl(MongoTemplate mongo) {
        this.mongo = mongo;
    }

    @Override
    public Page<SupportTicket> search(String query, SupportTicketStatus status, UUID categoryId,
                                      UUID priorityId, Boolean escalated, Pageable pageable) {
        List<Criteria> filters = new ArrayList<>();
        if (status != null) filters.add(Criteria.where("status").is(status));
        if (categoryId != null) filters.add(Criteria.where("category_id").is(categoryId));
        if (priorityId != null) filters.add(Criteria.where("priority_id").is(priorityId));
        if (escalated != null) filters.add(Criteria.where("escalated").is(escalated));
        if (query != null && !query.isBlank()) {
            String escaped = Pattern.quote(query.trim());
            filters.add(new Criteria().orOperator(
                    Criteria.where("ticket_reference").regex(escaped, "i"),
                    Criteria.where("subject").regex(escaped, "i"),
                    Criteria.where("description").regex(escaped, "i")));
        }
        Query mongoQuery = new Query();
        if (!filters.isEmpty()) mongoQuery.addCriteria(new Criteria().andOperator(filters));
        long total = mongo.count(mongoQuery, SupportTicket.class);
        mongoQuery.with(pageable);
        List<SupportTicket> rows = mongo.find(mongoQuery, SupportTicket.class);
        return PageableExecutionUtils.getPage(rows, pageable, () -> total);
    }
}
