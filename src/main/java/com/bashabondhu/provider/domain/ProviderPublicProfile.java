package com.bashabondhu.provider.domain;

import jakarta.persistence.*;
import java.net.URI;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.*;

@Entity
@Table(name = "provider_public_profiles")
public class ProviderPublicProfile {
    @Id
    @Column(name = "provider_id", nullable = false, updatable = false)
    private UUID providerId;

    @Column(name = "display_name", length = 120)
    private String displayName;

    @Column(name = "photo_url", length = 1000)
    private String photoUrl;

    @Column(name = "introduction", length = 2000)
    private String introduction;

    @Column(name = "years_of_experience")
    private Integer yearsOfExperience;

    @Column(name = "education_training", length = 2000)
    private String educationTraining;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "provider_profile_languages", joinColumns = @JoinColumn(name = "provider_id"))
    @OrderColumn(name = "language_order")
    @Column(name = "language", nullable = false, length = 50)
    private List<String> languages = new ArrayList<>();

    @Column(name = "booking_available", nullable = false)
    private boolean bookingAvailable = true;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "provider_profile_skills", joinColumns = @JoinColumn(name = "provider_id"))
    @OrderColumn(name = "skill_order")
    @Column(name = "skill", nullable = false, length = 80)
    private List<String> skills = new ArrayList<>();

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "provider_profile_schedule", joinColumns = @JoinColumn(name = "provider_id"))
    @OrderColumn(name = "slot_order")
    private List<WorkingScheduleSlot> workingSchedule = new ArrayList<>();

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "provider_profile_blocked_dates", joinColumns = @JoinColumn(name = "provider_id"))
    @OrderColumn(name = "date_order")
    private List<BlockedDate> blockedDates = new ArrayList<>();

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "provider_profile_portfolio", joinColumns = @JoinColumn(name = "provider_id"))
    @OrderColumn(name = "item_order")
    private List<PortfolioImage> portfolioImages = new ArrayList<>();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected ProviderPublicProfile() {}

    public ProviderPublicProfile(UUID providerId) {
        this.providerId = Objects.requireNonNull(providerId, "Provider ID is required.");
        this.bookingAvailable = true;
        this.updatedAt = Instant.now();
    }

    public void update(String displayName,
                       String photoUrl,
                       String introduction,
                       Integer yearsOfExperience,
                       String educationTraining,
                       List<String> languages,
                       boolean bookingAvailable,
                       List<String> skills,
                       List<WorkingScheduleSlot> workingSchedule,
                       List<BlockedDate> blockedDates,
                       List<PortfolioImage> portfolioImages) {
        this.displayName = cleanOptional(displayName, 120, "Display name");
        this.photoUrl = validateHttpUrl(photoUrl, "Profile photo URL");
        this.introduction = cleanOptional(introduction, 2000, "Professional introduction");
        if (yearsOfExperience != null && (yearsOfExperience < 0 || yearsOfExperience > 60)) {
            throw new IllegalArgumentException("Years of experience must be between 0 and 60.");
        }
        this.yearsOfExperience = yearsOfExperience;
        this.educationTraining = cleanOptional(educationTraining, 2000, "Education and training");
        this.languages.clear();
        if (languages != null) {
            if (languages.size() > 12) throw new IllegalArgumentException("You can list up to 12 languages.");
            Set<String> languageNames = new LinkedHashSet<>();
            for (String raw : languages) {
                if (raw == null || raw.isBlank()) continue;
                String value = raw.trim();
                if (value.length() > 50) throw new IllegalArgumentException("Each language must be 50 characters or fewer.");
                if (languageNames.add(value.toLowerCase(Locale.ROOT))) this.languages.add(value);
            }
        }
        this.bookingAvailable = bookingAvailable;

        this.skills.clear();
        if (skills != null) {
            if (skills.size() > 25) throw new IllegalArgumentException("You can list up to 25 skills.");
            Set<String> seen = new LinkedHashSet<>();
            for (String raw : skills) {
                if (raw == null || raw.isBlank()) continue;
                String trimmed = raw.trim();
                if (trimmed.length() > 80) throw new IllegalArgumentException("Each skill must be 80 characters or fewer.");
                if (seen.add(trimmed.toLowerCase(Locale.ROOT))) {
                    this.skills.add(trimmed);
                }
            }
        }

        this.workingSchedule.clear();
        if (workingSchedule != null) {
            if (workingSchedule.size() > 7) throw new IllegalArgumentException("Working schedule supports at most 7 days.");
            Set<DayOfWeek> daysSeen = EnumSet.noneOf(DayOfWeek.class);
            for (WorkingScheduleSlot slot : workingSchedule) {
                if (slot == null || slot.getDayOfWeek() == null) {
                    throw new IllegalArgumentException("Schedule day is required.");
                }
                if (!daysSeen.add(slot.getDayOfWeek())) {
                    throw new IllegalArgumentException("Duplicate schedule entry for " + slot.getDayOfWeek() + ".");
                }
                if (slot.isActive()) {
                    if (slot.getStartTime() == null || slot.getEndTime() == null
                            || !slot.getEndTime().isAfter(slot.getStartTime())) {
                        throw new IllegalArgumentException("End time must be after start time for " + slot.getDayOfWeek() + ".");
                    }
                    if ((slot.getBreakStart() == null) != (slot.getBreakEnd() == null))
                        throw new IllegalArgumentException("Both break start and break end are required for " + slot.getDayOfWeek() + ".");
                    if (slot.getBreakStart() != null && (!slot.getBreakStart().isAfter(slot.getStartTime())
                            || !slot.getBreakEnd().isAfter(slot.getBreakStart())
                            || !slot.getBreakEnd().isBefore(slot.getEndTime())))
                        throw new IllegalArgumentException("Break time must be inside working hours for " + slot.getDayOfWeek() + ".");
                }
                this.workingSchedule.add(slot);
            }
        }

        this.blockedDates.clear();
        if (blockedDates != null) {
            if (blockedDates.size() > 100) throw new IllegalArgumentException("You can block up to 100 dates.");
            Set<LocalDate> datesSeen = new HashSet<>();
            for (BlockedDate blocked : blockedDates) {
                if (blocked == null || blocked.getDate() == null) throw new IllegalArgumentException("Blocked date is required.");
                if (blocked.getDate().isBefore(LocalDate.now())) throw new IllegalArgumentException("A blocked date must be today or in the future.");
                if (!datesSeen.add(blocked.getDate())) throw new IllegalArgumentException("A date can only be blocked once.");
                String label = cleanOptional(blocked.getLabel(), 100, "Availability note");
                this.blockedDates.add(new BlockedDate(blocked.getDate(), blocked.isHoliday(), label));
            }
        }

        List<PortfolioImage> existingPortfolio = new ArrayList<>(this.portfolioImages);
        this.portfolioImages.clear();
        if (portfolioImages != null) {
            if (portfolioImages.size() > 12) throw new IllegalArgumentException("You can upload up to 12 portfolio images.");
            for (PortfolioImage item : portfolioImages) {
                if (item == null) continue;
                String url = item.getImageUrl() != null && item.getImageUrl().startsWith("cloudinary:")
                        ? item.getImageUrl() : validateHttpUrl(item.getImageUrl(), "Portfolio image URL");
                if (url == null) throw new IllegalArgumentException("Portfolio image URL is required.");
                String caption = cleanOptional(item.getCaption(), 180, "Portfolio caption");
                String title = cleanOptional(item.getTitle(), 120, "Project title");
                if (title == null) throw new IllegalArgumentException("Project title is required.");
                String description = cleanOptional(item.getDescription(), 1000, "Project description");
                String category = cleanOptional(item.getServiceCategory(), 120, "Service category");
                if (item.getCompletedAt() != null && item.getCompletedAt().isAfter(LocalDate.now()))
                    throw new IllegalArgumentException("Project completion date cannot be in the future.");
                PortfolioImage prior = existingPortfolio.stream().filter(old -> old.getItemId().equals(item.getItemId())).findFirst().orElse(null);
                boolean unchanged = prior != null && prior.sameContent(url, title, description, category, item.getCompletedAt());
                this.portfolioImages.add(new PortfolioImage(item.getItemId(), url, title, description, category,
                        item.getCompletedAt(), caption, unchanged ? prior.getReviewStatus() : PortfolioReviewStatus.PENDING,
                        unchanged ? prior.getRejectionReason() : null));
            }
        }

        this.updatedAt = Instant.now();
    }

    @PrePersist
    @PreUpdate
    void touch() {
        updatedAt = Instant.now();
    }

    private static String cleanOptional(String value, int maxLen, String label) {
        if (value == null || value.isBlank()) return null;
        String trimmed = value.trim();
        if (trimmed.length() > maxLen) throw new IllegalArgumentException(label + " must be " + maxLen + " characters or fewer.");
        return trimmed;
    }

    private static String validateHttpUrl(String value, String label) {
        if (value == null || value.isBlank()) return null;
        String trimmed = value.trim();
        if (trimmed.length() > 1000) throw new IllegalArgumentException(label + " is too long.");
        try {
            URI uri = URI.create(trimmed);
            String scheme = uri.getScheme();
            if (!("https".equalsIgnoreCase(scheme) || "http".equalsIgnoreCase(scheme)) || uri.getHost() == null) {
                throw new IllegalArgumentException(label + " must be a valid HTTP or HTTPS URL.");
            }
            return trimmed;
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException(label + " must be a valid HTTP or HTTPS URL.");
        }
    }

    public UUID getProviderId() { return providerId; }
    public String getDisplayName() { return displayName; }
    public String getPhotoUrl() { return photoUrl; }
    public String getIntroduction() { return introduction; }
    public Integer getYearsOfExperience() { return yearsOfExperience; }
    public String getEducationTraining() { return educationTraining; }
    public List<String> getLanguages() { return List.copyOf(languages); }
    public boolean isBookingAvailable() { return bookingAvailable; }
    public List<String> getSkills() { return List.copyOf(skills); }
    public List<WorkingScheduleSlot> getWorkingSchedule() { return List.copyOf(workingSchedule); }
    public List<BlockedDate> getBlockedDates() { return List.copyOf(blockedDates); }
    public List<PortfolioImage> getPortfolioImages() { return List.copyOf(portfolioImages); }
    public boolean reviewPortfolio(UUID itemId, PortfolioReviewStatus status, String reason) {
        for (PortfolioImage item : portfolioImages) {
            if (itemId.equals(item.getItemId())) { item.review(status, reason); return true; }
        }
        return false;
    }
    public Instant getUpdatedAt() { return updatedAt; }

    @Embeddable
    public static class WorkingScheduleSlot {
        @Enumerated(EnumType.STRING)
        @Column(name = "day_of_week", nullable = false, length = 12)
        private DayOfWeek dayOfWeek;

        @Column(name = "start_time")
        private LocalTime startTime;

        @Column(name = "end_time")
        private LocalTime endTime;

        @Column(name = "break_start") private LocalTime breakStart;
        @Column(name = "break_end") private LocalTime breakEnd;

        @Column(name = "active", nullable = false)
        private boolean active;

        protected WorkingScheduleSlot() {}

        public WorkingScheduleSlot(DayOfWeek dayOfWeek, LocalTime startTime, LocalTime endTime, boolean active) {
            this(dayOfWeek, startTime, endTime, null, null, active);
        }

        public WorkingScheduleSlot(DayOfWeek dayOfWeek, LocalTime startTime, LocalTime endTime,
                LocalTime breakStart, LocalTime breakEnd, boolean active) {
            this.dayOfWeek = dayOfWeek;
            this.startTime = startTime;
            this.endTime = endTime;
            this.breakStart = breakStart;
            this.breakEnd = breakEnd;
            this.active = active;
        }

        public DayOfWeek getDayOfWeek() { return dayOfWeek; }
        public LocalTime getStartTime() { return startTime; }
        public LocalTime getEndTime() { return endTime; }
        public LocalTime getBreakStart() { return breakStart; }
        public LocalTime getBreakEnd() { return breakEnd; }
        public boolean isActive() { return active; }
    }

    @Embeddable
    public static class BlockedDate {
        @Column(name = "blocked_date", nullable = false) private LocalDate date;
        @Column(name = "is_holiday", nullable = false) private boolean holiday;
        @Column(name = "availability_note", length = 100) private String label;
        protected BlockedDate() {}
        public BlockedDate(LocalDate date, boolean holiday, String label) { this.date=date;this.holiday=holiday;this.label=label; }
        public LocalDate getDate() { return date; }
        public boolean isHoliday() { return holiday; }
        public String getLabel() { return label; }
    }

    @Embeddable
    public static class PortfolioImage {
        @Column(name = "item_id", nullable = false) private UUID itemId;
        @Column(name = "image_url", nullable = false, length = 1000) private String imageUrl;
        @Column(name = "project_title", length = 120) private String title;
        @Column(name = "project_description", length = 1000) private String description;
        @Column(name = "service_category", length = 120) private String serviceCategory;
        @Column(name = "completed_at") private LocalDate completedAt;
        @Enumerated(EnumType.STRING) @Column(name = "review_status", length = 16) private PortfolioReviewStatus reviewStatus;
        @Column(name = "rejection_reason", length = 500) private String rejectionReason;
        @Column(name = "caption", length = 180) private String caption;

        protected PortfolioImage() {}
        public PortfolioImage(String imageUrl, String caption) {
            this(null, imageUrl, caption == null || caption.isBlank() ? "Portfolio project" : caption,
                    null, null, null, caption, PortfolioReviewStatus.PENDING, null);
        }
        public PortfolioImage(UUID itemId, String imageUrl, String title, String description,
                String serviceCategory, LocalDate completedAt, String caption) {
            this(itemId, imageUrl, title, description, serviceCategory, completedAt, caption, PortfolioReviewStatus.PENDING, null);
        }
        private PortfolioImage(UUID itemId, String imageUrl, String title, String description,
                String serviceCategory, LocalDate completedAt, String caption,
                PortfolioReviewStatus reviewStatus, String rejectionReason) {
            this.itemId = itemId == null ? UUID.randomUUID() : itemId;
            this.imageUrl = imageUrl; this.title = title; this.description = description;
            this.serviceCategory = serviceCategory; this.completedAt = completedAt; this.caption = caption;
            this.reviewStatus = reviewStatus == null ? PortfolioReviewStatus.PENDING : reviewStatus;
            this.rejectionReason = rejectionReason;
        }
        boolean sameContent(String url, String title, String description, String category, LocalDate date) {
            return Objects.equals(imageUrl, url) && Objects.equals(this.title, title)
                    && Objects.equals(this.description, description) && Objects.equals(serviceCategory, category)
                    && Objects.equals(completedAt, date);
        }
        void review(PortfolioReviewStatus status, String reason) { this.reviewStatus = status; this.rejectionReason = reason; }
        public UUID getItemId() { return itemId; }
        public String getImageUrl() { return imageUrl; }
        public String getCaption() { return caption; }
        public String getTitle() { return title; }
        public String getDescription() { return description; }
        public String getServiceCategory() { return serviceCategory; }
        public LocalDate getCompletedAt() { return completedAt; }
        public PortfolioReviewStatus getReviewStatus() { return reviewStatus == null ? PortfolioReviewStatus.PENDING : reviewStatus; }
        public String getRejectionReason() { return rejectionReason; }
    }
}
