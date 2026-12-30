package com.bashabondhu.auth.domain;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import java.time.Instant;
import java.util.UUID;

@Document(collection = "users")
@CompoundIndex(name = "ix_users_role_status_created", def = "{'role': 1, 'status': 1, 'created_at': -1}")
public class UserAccount {
    @Id
    private UUID id;

    @Field("full_name")
    private String fullName;

    @Indexed(name = "uk_users_email", unique = true)
    private String email;

    // Sparse index allows multiple accounts without a phone number (null).
    @Indexed(name = "uk_users_phone", unique = true, sparse = true)
    private String phone;

    @Field("photo_url")
    private String photoUrl;

    @Field("password_hash")
    private String passwordHash;

    @Field("token_version")
    private int tokenVersion;

    private Role role;

    private AccountStatus status = AccountStatus.ACTIVE;

    @Field("email_verified")
    private boolean emailVerified = false;

    @Field("created_at")
    @Indexed(name = "ix_users_created")
    private Instant createdAt;

    @Field("updated_at")
    private Instant updatedAt;

    protected UserAccount() {}

    public UserAccount(String fullName, String email, String phone, String passwordHash, Role role) {
        this.id = UUID.randomUUID();
        this.fullName = fullName;
        this.email = email;
        this.phone = phone;
        this.passwordHash = passwordHash;
        this.role = role;
        this.createdAt = Instant.now();
        this.updatedAt = this.createdAt;
    }

    public UUID getId() { return id; }
    public String getFullName() { return fullName; }
    public String getEmail() { return email; }
    public String getPhone() { return phone; }
    public String getPhotoUrl() { return photoUrl; }
    public String getPasswordHash() { return passwordHash; }
    public int getTokenVersion() { return tokenVersion; }
    public void updateProfile(String fullName, String phone) {
        this.fullName = fullName.trim();
        this.phone = phone == null || phone.isBlank() ? null : phone.trim();
        this.updatedAt = Instant.now();
    }
    public void updatePhotoUrl(String photoUrl) {
        this.photoUrl = photoUrl;
        this.updatedAt = Instant.now();
    }
    public void updatePasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
        this.tokenVersion++;
        this.updatedAt = Instant.now();
    }
    public Role getRole() { return role; }
    public void setRole(Role role) {
        if (this.role != role) {
            this.role = role;
            this.tokenVersion++;
            this.updatedAt = Instant.now();
        }
    }
    public Instant getCreatedAt() { return createdAt; }
    public boolean isActive() { return status == AccountStatus.ACTIVE; }
    public AccountStatus getStatus() { return status; }
    public void setStatus(AccountStatus status) {
        if (this.status != status) {
            this.status = status;
            this.tokenVersion++;
            this.updatedAt = Instant.now();
        }
    }
    public boolean isEmailVerified() { return emailVerified; }
    public void setEmailVerified(boolean emailVerified) {
        this.emailVerified = emailVerified;
        this.updatedAt = Instant.now();
    }
}
