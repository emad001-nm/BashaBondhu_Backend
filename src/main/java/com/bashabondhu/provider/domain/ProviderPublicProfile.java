package com.bashabondhu.provider.domain;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import java.net.URI;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.*;

@Document(collection = "provider_public_profiles")
public class ProviderPublicProfile {
    @Id
    private UUID providerId;

    @Field("display_name")
    private String displayName;

    @Field("photo_url")
    private String photoUrl;

    private String introduction;

    @Field("years_of_experience")
    private Integer yearsOfExperience;

    @Field("education_training")
    private String educationTraining;

    private List<String> languages = new ArrayList<>();

    @Field("booking_available")
    private boolean bookingAvailable = true;

    private List<String> skills = new ArrayList<>();

    @Field("working_schedule")
    private List<WorkingScheduleSlot> workingSchedule = new ArrayList<>();

    @Field("blocked_dates")
    private List<BlockedDate> blockedDates = new ArrayList<>();

    @Field("portfolio_images")
    private List<PortfolioImage> portfolioImages = new ArrayList<>();

    @Field("updated_at")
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
            if (itemId.equals(item.getItemId())) {
                item.review(status, reason);
                this.updatedAt = Instant.now();
                return true;
            }
        }
        return false;
    }
    public Instant getUpdatedAt() { return updatedAt; }

    public static class WorkingScheduleSlot {
        private DayOfWeek dayOfWeek;
        private LocalTime startTime;
        private LocalTime endTime;
        private LocalTime breakStart;
        private LocalTime breakEnd;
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

    public static class BlockedDate {
        private LocalDate date;
        private boolean holiday;
        private String label;

        protected BlockedDate() {}
        public BlockedDate(LocalDate date, boolean holiday, String label) {
            this.date = date;
            this.holiday = holiday;
            this.label = label;
        }
        public LocalDate getDate() { return date; }
        public boolean isHoliday() { return holiday; }
        public String getLabel() { return label; }
    }

    public static class PortfolioImage {
        private UUID itemId;
        private String imageUrl;
        private String title;
        private String description;
        private String serviceCategory;
        private LocalDate completedAt;
        private PortfolioReviewStatus reviewStatus;
        private String rejectionReason;
        private String caption;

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
            this.imageUrl = imageUrl;
            this.title = title;
            this.description = description;
            this.serviceCategory = serviceCategory;
            this.completedAt = completedAt;
            this.caption = caption;
            this.reviewStatus = reviewStatus == null ? PortfolioReviewStatus.PENDING : reviewStatus;
            this.rejectionReason = rejectionReason;
        }
        boolean sameContent(String url, String title, String description, String category, LocalDate date) {
            return Objects.equals(imageUrl, url) && Objects.equals(this.title, title)
                    && Objects.equals(this.description, description) && Objects.equals(serviceCategory, category)
                    && Objects.equals(completedAt, date);
        }
        void review(PortfolioReviewStatus status, String reason) {
            this.reviewStatus = status;
            this.rejectionReason = reason;
        }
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
