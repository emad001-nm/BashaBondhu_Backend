package com.bashabondhu.payment.persistence;

import com.bashabondhu.booking.domain.Booking;
import com.bashabondhu.booking.domain.BookingStatus;
import com.bashabondhu.payment.domain.PaymentReconciliation;
import com.bashabondhu.payment.domain.PaymentStatus;
import com.bashabondhu.payment.domain.PaymentTransaction;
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
public class PaymentTransactionRepositoryImpl implements PaymentTransactionRepositoryCustom {
    private final MongoTemplate mongo;

    public PaymentTransactionRepositoryImpl(MongoTemplate mongo) {
        this.mongo = mongo;
    }

    @Override
    public Optional<PaymentTransaction> findByIdForUpdate(UUID id) {
        return Optional.ofNullable(mongo.findById(id, PaymentTransaction.class));
    }

    @Override
    public long countAwaitingReconciliation() {
        List<UUID> reconciledIds = mongo.findDistinct(new Query(), "payment_id", PaymentReconciliation.class, UUID.class);
        Criteria c = Criteria.where("status").in(PaymentStatus.PENDING, PaymentStatus.FAILED);
        if (!reconciledIds.isEmpty()) c = c.and("_id").nin(reconciledIds);
        return mongo.count(new Query(c), PaymentTransaction.class);
    }

    @Override
    public long countUnpaidBookings() {
        List<UUID> paidBookingIds = mongo.findDistinct(
                new Query(Criteria.where("booking_id").ne(null)),
                "booking_id",
                PaymentTransaction.class,
                UUID.class);
        Criteria c = Criteria.where("status").in(BookingStatus.CUSTOMER_CONFIRMED, BookingStatus.CLOSED);
        if (!paidBookingIds.isEmpty()) c = c.and("_id").nin(paidBookingIds);
        return mongo.count(new Query(c), Booking.class);
    }

    @Override
    public Page<PaymentTransaction> search(String term, PaymentStatus status, boolean failedOnly,
                                           boolean awaitingReconciliation, Pageable pageable) {
        List<Criteria> filters = new ArrayList<>();
        if (term != null && !term.isBlank()) {
            String escaped = Pattern.quote(term.trim());
            filters.add(new Criteria().orOperator(
                    Criteria.where("transaction_id").regex(escaped, "i"),
                    Criteria.where("gateway_reference").regex(escaped, "i")));
        }
        if (status == PaymentStatus.PAID) {
            filters.add(Criteria.where("status").in(PaymentStatus.PAID, PaymentStatus.SUCCEEDED));
        } else if (status != null && status != PaymentStatus.UNPAID) {
            filters.add(Criteria.where("status").is(status));
        }
        if (failedOnly) filters.add(Criteria.where("status").is(PaymentStatus.FAILED));
        if (awaitingReconciliation) {
            List<UUID> reconciledIds = mongo.findDistinct(new Query(), "payment_id", PaymentReconciliation.class, UUID.class);
            Criteria await = Criteria.where("status").in(PaymentStatus.PENDING, PaymentStatus.FAILED);
            if (!reconciledIds.isEmpty()) await = await.and("_id").nin(reconciledIds);
            filters.add(await);
        }
        Query query = new Query();
        if (!filters.isEmpty()) query.addCriteria(new Criteria().andOperator(filters));
        long total = mongo.count(query, PaymentTransaction.class);
        query.with(pageable);
        List<PaymentTransaction> rows = mongo.find(query, PaymentTransaction.class);
        return PageableExecutionUtils.getPage(rows, pageable, () -> total);
    }
}
