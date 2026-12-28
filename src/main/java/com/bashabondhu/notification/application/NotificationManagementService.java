package com.bashabondhu.notification.application;

import com.bashabondhu.admin.domain.AdminAuditRecord;
import com.bashabondhu.admin.persistence.AdminAuditRepository;
import com.bashabondhu.common.exception.ConflictException;
import com.bashabondhu.common.exception.NotFoundException;
import com.bashabondhu.notification.api.NotificationDtos.*;
import com.bashabondhu.notification.domain.*;
import com.bashabondhu.notification.persistence.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.support.PageableExecutionUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;
import java.util.regex.Pattern;

@Service
public class NotificationManagementService {
    private final NotificationTemplateRepository templates;
    private final NotificationRuleRepository rules;
    private final PlatformAnnouncementRepository announcements;
    private final NotificationDeliveryRepository deliveries;
    private final AdminAuditRepository audits;
    private final MongoTemplate mongo;

    public NotificationManagementService(NotificationTemplateRepository templates,
                                         NotificationRuleRepository rules,
                                         PlatformAnnouncementRepository announcements,
                                         NotificationDeliveryRepository deliveries,
                                         AdminAuditRepository audits,
                                         MongoTemplate mongo) {
        this.templates = templates;
        this.rules = rules;
        this.announcements = announcements;
        this.deliveries = deliveries;
        this.audits = audits;
        this.mongo = mongo;
    }

    @Transactional(readOnly = true)
    public Summary summary() {
        long publishedCount = mongo.count(new Query(Criteria.where("status").is(AnnouncementStatus.PUBLISHED)),
                PlatformAnnouncement.class);
        long enabledRules = mongo.count(new Query(Criteria.where("enabled").is(true)), NotificationRule.class);
        return new Summary(
                announcements.count(),
                publishedCount,
                templates.count(),
                enabledRules,
                deliveries.countByStatus(NotificationDeliveryStatus.QUEUED),
                deliveries.countByStatus(NotificationDeliveryStatus.SENT),
                deliveries.countByStatus(NotificationDeliveryStatus.DELIVERED),
                deliveries.countByStatus(NotificationDeliveryStatus.FAILED));
    }

    public List<ChannelCapability> capabilities() {
        return Arrays.stream(NotificationChannel.values())
                .map(c -> new ChannelCapability(c, false, "NOT_CONNECTED",
                        c == NotificationChannel.SMS ? "SMS delivery is unavailable until an SMS provider is configured."
                                : c == NotificationChannel.EMAIL ? "Email delivery is not connected yet."
                                : "In-app delivery and recipient feed are not connected yet."))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<Template> listTemplates() {
        return templates.findAll(Sort.by("eventType", "channel")).stream().map(this::templateView).toList();
    }

    @Transactional
    public Template saveTemplate(UUID actor, UUID id, TemplateRequest req, String remote) {
        NotificationTemplate template;
        if (id == null) {
            if (templates.findByEventTypeAndChannel(req.eventType(), req.channel()).isPresent())
                throw new ConflictException("A template already exists for this event and channel. Edit the existing template.");
            template = templates.save(new NotificationTemplate(req.eventType(), req.channel(), req.name(),
                    req.subject(), req.body(), req.active(), actor));
        } else {
            template = templates.findById(id).orElseThrow(() -> new NotFoundException("Notification template not found."));
            if (template.getEventType() != req.eventType() || template.getChannel() != req.channel())
                throw new ConflictException("A template cannot be moved to a different event or channel.");
            String before = template.getName() + "; active=" + template.isActive()
                    + "; subject=" + template.getSubject() + "; body=" + template.getBody();
            template.update(req.eventType(), req.channel(), req.name(), req.subject(), req.body(), req.active(), actor);
            template = templates.save(template);
            audits.save(new AdminAuditRecord(actor, "NOTIFICATION_TEMPLATE_UPDATED", "NOTIFICATION_TEMPLATE",
                    id.toString(), before, req.name() + "; active=" + req.active(), remote));
            return templateView(template);
        }
        audits.save(new AdminAuditRecord(actor, "NOTIFICATION_TEMPLATE_CREATED", "NOTIFICATION_TEMPLATE",
                template.getId().toString(), null, req.eventType() + " / " + req.channel() + " / " + req.name(), remote));
        return templateView(template);
    }

    @Transactional(readOnly = true)
    public List<Rule> listRules() {
        Map<String, NotificationRule> saved = new HashMap<>();
        rules.findAll().forEach(r -> saved.put(key(r.getEventType(), r.getChannel()), r));
        List<Rule> result = new ArrayList<>();
        for (NotificationEvent event : NotificationEvent.values()) {
            for (NotificationChannel channel : NotificationChannel.values()) {
                NotificationRule rule = saved.get(key(event, channel));
                result.add(rule == null ? new Rule(null, event, channel, false, false, null) : ruleView(rule));
            }
        }
        return result;
    }

    @Transactional
    public Rule setRule(UUID actor, RuleRequest req, String remote) {
        if (req.enabled() && req.channel() == NotificationChannel.SMS)
            throw new ConflictException("SMS cannot be enabled until an SMS provider is integrated.");
        NotificationRule rule = rules.findByEventTypeAndChannel(req.eventType(), req.channel()).orElse(null);
        boolean before = rule != null && rule.isEnabled();
        if (rule == null) {
            rule = rules.save(new NotificationRule(req.eventType(), req.channel(), req.enabled(), actor));
        } else {
            rule.set(req.eventType(), req.channel(), req.enabled(), actor);
            rule = rules.save(rule);
        }
        audits.save(new AdminAuditRecord(actor, "NOTIFICATION_RULE_UPDATED", "NOTIFICATION_RULE",
                key(req.eventType(), req.channel()), Boolean.toString(before), Boolean.toString(req.enabled()), remote));
        return ruleView(rule);
    }

    @Transactional(readOnly = true)
    public Page<Announcement> listAnnouncements(String query, AnnouncementStatus status, Pageable pageable) {
        List<Criteria> filters = new ArrayList<>();
        if (query != null && !query.isBlank()) {
            String escaped = Pattern.quote(query.trim());
            filters.add(new Criteria().orOperator(
                    Criteria.where("title").regex(escaped, "i"),
                    Criteria.where("body").regex(escaped, "i")));
        }
        if (status != null) filters.add(Criteria.where("status").is(status));
        Query mongoQuery = new Query();
        if (!filters.isEmpty()) mongoQuery.addCriteria(new Criteria().andOperator(filters));
        long total = mongo.count(mongoQuery, PlatformAnnouncement.class);
        mongoQuery.with(pageable);
        List<PlatformAnnouncement> rows = mongo.find(mongoQuery, PlatformAnnouncement.class);
        return PageableExecutionUtils.getPage(rows, pageable, () -> total).map(this::announcementView);
    }

    @Transactional
    public Announcement createAnnouncement(UUID actor, AnnouncementRequest req, String remote) {
        PlatformAnnouncement item = announcements.save(new PlatformAnnouncement(
                req.title(), req.body(), req.channels(), req.publishAt(), req.expiresAt(), actor));
        audits.save(new AdminAuditRecord(actor, "ANNOUNCEMENT_CREATED", "ANNOUNCEMENT",
                item.getId().toString(), null, item.getTitle() + "; channels=" + item.getChannels(), remote));
        return announcementView(item);
    }

    @Transactional
    public Announcement updateAnnouncement(UUID actor, UUID id, AnnouncementRequest req, String remote) {
        PlatformAnnouncement item = announcements.findById(id)
                .orElseThrow(() -> new NotFoundException("Announcement not found."));
        if (item.getStatus() == AnnouncementStatus.ARCHIVED)
            throw new ConflictException("Archived announcements cannot be edited.");
        String before = item.getTitle() + "; " + item.getStatus();
        item.update(req.title(), req.body(), req.channels(), req.publishAt(), req.expiresAt(), actor);
        item = announcements.save(item);
        audits.save(new AdminAuditRecord(actor, "ANNOUNCEMENT_UPDATED", "ANNOUNCEMENT",
                id.toString(), before, item.getTitle() + "; " + item.getStatus(), remote));
        return announcementView(item);
    }

    @Transactional
    public Announcement publish(UUID actor, UUID id, String remote) {
        PlatformAnnouncement item = announcements.findById(id)
                .orElseThrow(() -> new NotFoundException("Announcement not found."));
        AnnouncementStatus before = item.getStatus();
        item.publish(Instant.now());
        item = announcements.save(item);
        audits.save(new AdminAuditRecord(actor, "ANNOUNCEMENT_PUBLISHED", "ANNOUNCEMENT",
                id.toString(), before.name(), item.getStatus().name(), remote));
        return announcementView(item);
    }

    @Transactional
    public Announcement archive(UUID actor, UUID id, String reason, String remote) {
        PlatformAnnouncement item = announcements.findById(id)
                .orElseThrow(() -> new NotFoundException("Announcement not found."));
        AnnouncementStatus before = item.getStatus();
        item.archive();
        item = announcements.save(item);
        audits.save(new AdminAuditRecord(actor, "ANNOUNCEMENT_ARCHIVED", "ANNOUNCEMENT",
                id.toString(), before.name(), reason.trim(), remote));
        return announcementView(item);
    }

    @Transactional(readOnly = true)
    public Page<Delivery> listDeliveries(NotificationDeliveryStatus status, NotificationChannel channel, Pageable pageable) {
        List<Criteria> filters = new ArrayList<>();
        if (status != null) filters.add(Criteria.where("status").is(status));
        if (channel != null) filters.add(Criteria.where("channel").is(channel));
        Query mongoQuery = new Query();
        if (!filters.isEmpty()) mongoQuery.addCriteria(new Criteria().andOperator(filters));
        long total = mongo.count(mongoQuery, NotificationDelivery.class);
        mongoQuery.with(pageable);
        List<NotificationDelivery> rows = mongo.find(mongoQuery, NotificationDelivery.class);
        return PageableExecutionUtils.getPage(rows, pageable, () -> total)
                .map(d -> new Delivery(d.getId(), d.getRecipientId(), d.getEventType(), d.getChannel(),
                        d.getStatus(), d.getProviderReference(), d.getFailureReason(), d.getCreatedAt(), d.getUpdatedAt()));
    }

    private String key(NotificationEvent e, NotificationChannel c) { return e.name() + ":" + c.name(); }
    private Template templateView(NotificationTemplate t) {
        return new Template(t.getId(), t.getEventType(), t.getChannel(), t.getName(), t.getSubject(), t.getBody(), t.isActive(), t.getUpdatedAt());
    }
    private Rule ruleView(NotificationRule r) {
        return new Rule(r.getId(), r.getEventType(), r.getChannel(), r.isEnabled(), false, r.getUpdatedAt());
    }
    private Announcement announcementView(PlatformAnnouncement a) {
        return new Announcement(a.getId(), a.getTitle(), a.getBody(), a.getStatus(), a.getChannels(),
                a.getPublishAt(), a.getExpiresAt(), a.getCreatedBy(), a.getCreatedAt(), a.getUpdatedAt());
    }
}
