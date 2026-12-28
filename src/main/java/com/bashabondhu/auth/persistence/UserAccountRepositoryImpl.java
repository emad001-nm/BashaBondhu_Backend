package com.bashabondhu.auth.persistence;

import com.bashabondhu.auth.domain.AccountStatus;
import com.bashabondhu.auth.domain.Role;
import com.bashabondhu.auth.domain.UserAccount;
import org.bson.Document;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.aggregation.DateOperators;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.support.PageableExecutionUtils;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.*;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Repository
public class UserAccountRepositoryImpl implements UserAccountRepositoryCustom {
    private final MongoTemplate mongo;

    public UserAccountRepositoryImpl(MongoTemplate mongo) {
        this.mongo = mongo;
    }

    @Override
    public Set<UUID> findIdsByRoleAndStatus(Role role, AccountStatus status) {
        Query query = new Query(Criteria.where("role").is(role).and("status").is(status));
        query.fields().include("_id");
        return mongo.find(query, UserAccount.class).stream()
                .map(UserAccount::getId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
    }

    @Override
    public List<RoleStatusCountRow> aggregateRoleStatusCounts() {
        Aggregation agg = Aggregation.newAggregation(
                Aggregation.group("role", "status").count().as("total"));
        List<Document> docs = mongo.aggregate(agg, UserAccount.class, Document.class).getMappedResults();
        List<RoleStatusCountRow> result = new ArrayList<>(docs.size());
        for (Document doc : docs) {
            Document id = doc.get("_id", Document.class);
            if (id == null) continue;
            String roleName = id.getString("role");
            String statusName = id.getString("status");
            if (roleName == null || statusName == null) continue;
            Number total = doc.get("total", Number.class);
            result.add(new RoleStatusCountRow(
                    Role.valueOf(roleName),
                    AccountStatus.valueOf(statusName),
                    total == null ? 0L : total.longValue()));
        }
        return result;
    }

    @Override
    public List<MonthlyRegistrationRow> aggregateRegistrationTrend(Instant fromDate) {
        Aggregation agg = Aggregation.newAggregation(
                Aggregation.match(Criteria.where("created_at").gte(fromDate)),
                Aggregation.project()
                        .and(DateOperators.Year.yearOf("created_at")).as("year")
                        .and(DateOperators.Month.monthOf("created_at")).as("month"),
                Aggregation.group("year", "month").count().as("countValue"),
                Aggregation.sort(Sort.Direction.ASC, "_id.year", "_id.month"));
        List<Document> docs = mongo.aggregate(agg, UserAccount.class, Document.class).getMappedResults();
        List<MonthlyRegistrationRow> result = new ArrayList<>(docs.size());
        for (Document doc : docs) {
            Document id = doc.get("_id", Document.class);
            if (id == null) continue;
            Number year = id.get("year", Number.class);
            Number month = id.get("month", Number.class);
            Number count = doc.get("countValue", Number.class);
            if (year == null || month == null) continue;
            result.add(new MonthlyRegistrationRow(
                    year.intValue() * 100 + month.intValue(),
                    count == null ? 0L : count.longValue()));
        }
        return result;
    }

    @Override
    public Page<UserAccount> search(String query, Role role, AccountStatus status, Pageable pageable) {
        Query mongoQuery = buildSearchQuery(query, role, status);
        long total = mongo.count(mongoQuery, UserAccount.class);
        mongoQuery.with(pageable);
        List<UserAccount> rows = mongo.find(mongoQuery, UserAccount.class);
        return PageableExecutionUtils.getPage(rows, pageable, () -> total);
    }

    @Override
    public Set<UUID> findMatchingIds(Role role, String query, int limit) {
        if (query == null || query.isBlank()) return Set.of();
        String trimmed = query.trim();
        try {
            UUID id = UUID.fromString(trimmed);
            Query byId = new Query(Criteria.where("_id").is(id));
            if (role != null) byId.addCriteria(Criteria.where("role").is(role));
            byId.fields().include("_id");
            UserAccount found = mongo.findOne(byId, UserAccount.class);
            return found == null ? Set.of() : Set.of(found.getId());
        } catch (IllegalArgumentException ignored) {
            // Fall through to text regex search.
        }
        Query mongoQuery = buildSearchQuery(trimmed, role, null);
        mongoQuery.fields().include("_id");
        mongoQuery.limit(Math.max(1, limit));
        return mongo.find(mongoQuery, UserAccount.class).stream()
                .map(UserAccount::getId)
                .collect(Collectors.toSet());
    }

    private Query buildSearchQuery(String query, Role role, AccountStatus status) {
        List<Criteria> filters = new ArrayList<>();
        if (role != null) filters.add(Criteria.where("role").is(role));
        if (status != null) filters.add(Criteria.where("status").is(status));
        if (query != null && !query.isBlank()) {
            String trimmed = query.trim();
            String escaped = Pattern.quote(trimmed);
            List<Criteria> ors = new ArrayList<>(List.of(
                    Criteria.where("full_name").regex(escaped, "i"),
                    Criteria.where("email").regex(escaped, "i"),
                    Criteria.where("phone").regex(escaped, "i")));
            try {
                ors.add(Criteria.where("_id").is(UUID.fromString(trimmed)));
            } catch (IllegalArgumentException ignored) {
                // Name/email/phone search remains available.
            }
            filters.add(new Criteria().orOperator(ors));
        }
        Query mongoQuery = new Query();
        if (!filters.isEmpty()) mongoQuery.addCriteria(new Criteria().andOperator(filters));
        return mongoQuery;
    }
}
