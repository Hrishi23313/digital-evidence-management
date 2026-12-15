package com.dems.model;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(
    name = "access_logs",
    indexes = {
        @Index(name = "idx_access_logs_evidence", columnList = "evidence_id"),
        @Index(name = "idx_access_logs_user", columnList = "user_id"),
        @Index(name = "idx_access_logs_timestamp", columnList = "accessed_at")
    }
)
public class AccessLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "evidence_id", nullable = false)
    private Evidence evidence;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private AuditAction action;

    @Column(name = "hash_matched")
    private Boolean hashMatched;

    @Column(name = "ip_address", length = 64)
    private String ipAddress;

    @Column(length = 500)
    private String details;

    @Column(name = "accessed_at", nullable = false, updatable = false)
    private Instant accessedAt;

    @PrePersist
    void onCreate() {
        if (accessedAt == null) {
            accessedAt = Instant.now();
        }
    }

    public Long getId() {
        return id;
    }

    public Evidence getEvidence() {
        return evidence;
    }

    public void setEvidence(Evidence evidence) {
        this.evidence = evidence;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public AuditAction getAction() {
        return action;
    }

    public void setAction(AuditAction action) {
        this.action = action;
    }

    public Boolean getHashMatched() {
        return hashMatched;
    }

    public void setHashMatched(Boolean hashMatched) {
        this.hashMatched = hashMatched;
    }

    public String getIpAddress() {
        return ipAddress;
    }

    public void setIpAddress(String ipAddress) {
        this.ipAddress = ipAddress;
    }

    public String getDetails() {
        return details;
    }

    public void setDetails(String details) {
        this.details = details;
    }

    public Instant getAccessedAt() {
        return accessedAt;
    }
}
