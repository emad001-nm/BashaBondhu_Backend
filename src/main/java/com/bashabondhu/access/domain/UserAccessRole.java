package com.bashabondhu.access.domain;

import com.bashabondhu.auth.domain.UserAccount;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "user_access_roles", uniqueConstraints = @UniqueConstraint(name = "uk_user_access_role", columnNames = {"user_id", "role_id"}))
public class UserAccessRole {
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "user_id", nullable = false)
    private UserAccount user;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "role_id", nullable = false)
    private AccessRole role;
    @Column(nullable = false, updatable = false)
    private Instant assignedAt;
    @Column(nullable = false, updatable = false)
    private UUID assignedBy;

    protected UserAccessRole() {}
    public UserAccessRole(UserAccount user, AccessRole role, UUID assignedBy) {
        this.user = user;
        this.role = role;
        this.assignedBy = assignedBy;
    }
    @PrePersist void onCreate() { assignedAt = Instant.now(); }
    public UUID getId() { return id; }
    public UserAccount getUser() { return user; }
    public AccessRole getRole() { return role; }
    public Instant getAssignedAt() { return assignedAt; }
    public UUID getAssignedBy() { return assignedBy; }
}
