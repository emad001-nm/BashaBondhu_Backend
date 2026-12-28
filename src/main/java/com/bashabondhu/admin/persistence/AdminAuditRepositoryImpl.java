package com.bashabondhu.admin.persistence;

import com.bashabondhu.admin.domain.AdminAuditRecord;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.support.PageableExecutionUtils;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;

@Repository
public class AdminAuditRepositoryImpl implements AdminAuditRepositoryCustom {
    private final MongoTemplate mongo;

    public AdminAuditRepositoryImpl(MongoTemplate mongo) {
        this.mongo = mongo;
    }

    @Override
    public Page<AdminAuditRecord> search(UUID actorId, String actorRole, String actionType,
                                         String entityType, String entityId, Instant from, Instant to,
                                         Pageable pageable) {
        List<Criteria> filters = new ArrayList<>();
        if (actorId != null) filters.add(Criteria.where("actor_id").is(actorId));
        if (actorRole != null && !actorRole.isBlank()) {
            filters.add(Criteria.where("actor_role").regex("^" + Pattern.quote(actorRole.trim()) + "$", "i"));
        }
        if (actionType != null && !actionType.isBlank()) {
            filters.add(Criteria.where("action_type").regex(Pattern.quote(actionType.trim()), "i"));
        }
        if (entityType != null && !entityType.isBlank()) {
            filters.add(Criteria.where("entity_type").regex("^" + Pattern.quote(entityType.trim()) + "$", "i"));
        }
        if (entityId != null && !entityId.isBlank()) {
            filters.add(Criteria.where("entity_id").regex(Pattern.quote(entityId.trim()), "i"));
        }
        if (from != null && to != null) {
            filters.add(Criteria.where("occurred_at").gte(from).lt(to));
        } else if (from != null) {
            filters.add(Criteria.where("occurred_at").gte(from));
        } else if (to != null) {
            filters.add(Criteria.where("occurred_at").lt(to));
        }
        Query query = new Query();
        if (!filters.isEmpty()) query.addCriteria(new Criteria().andOperator(filters));
        long total = mongo.count(query, AdminAuditRecord.class);
        query.with(pageable);
        List<AdminAuditRecord> rows = mongo.find(query, AdminAuditRecord.class);
        return PageableExecutionUtils.getPage(rows, pageable, () -> total);
    }
}
