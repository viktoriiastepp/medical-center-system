package com.medicalcenter.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * Edit lock on a patient record (Appendix G).
 * Unique patientId stops two rows for the same patient; {@code @Version} stops two users
 * both taking over an expired lock at the same moment (optimistic locking).
 */
@Entity
public class RecordLock {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private Long patientId;

    @Column(nullable = false)
    private String lockedBy;

    @Column(nullable = false)
    private LocalDateTime lockedAt;

    @Column(nullable = false)
    private LocalDateTime expiresAt;

    @Version
    private Long version;

    protected RecordLock() {
    }

    public RecordLock(Long patientId, String lockedBy, LocalDateTime lockedAt, LocalDateTime expiresAt) {
        this.patientId = patientId;
        this.lockedBy = lockedBy;
        this.lockedAt = lockedAt;
        this.expiresAt = expiresAt;
    }

    public boolean isExpired(LocalDateTime now) {
        return !now.isBefore(expiresAt);
    }

    public boolean isHeldBy(String username) {
        return lockedBy.equals(username);
    }

    public void renew(String username, LocalDateTime now, LocalDateTime newExpiry) {
        this.lockedBy = username;
        this.lockedAt = now;
        this.expiresAt = newExpiry;
    }

    public Long getId() { return id; }
    public Long getPatientId() { return patientId; }
    public String getLockedBy() { return lockedBy; }
    public LocalDateTime getLockedAt() { return lockedAt; }
    public LocalDateTime getExpiresAt() { return expiresAt; }
    public Long getVersion() { return version; }
}
