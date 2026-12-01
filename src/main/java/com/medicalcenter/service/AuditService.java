package com.medicalcenter.service;

import com.medicalcenter.model.AuditEntry;
import com.medicalcenter.model.UserAccount;
import com.medicalcenter.repository.AuditEntryRepository;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Service;

/** Records who changed which cost, budget or approval, and when. */
@Service
public class AuditService {

    private final AuditEntryRepository auditEntryRepository;
    private final Clock clock;

    public AuditService(AuditEntryRepository auditEntryRepository, Clock clock) {
        this.auditEntryRepository = auditEntryRepository;
        this.clock = clock;
    }

    public AuditEntry record(String entityType, String entityId, String field, Object oldValue, Object newValue,
                             UserAccount changedBy) {
        AuditEntry entry = new AuditEntry(entityType, entityId, field, text(oldValue), text(newValue),
                changedBy.getUsername(), LocalDateTime.now(clock));
        return auditEntryRepository.save(entry);
    }

    public List<AuditEntry> findAll() {
        return auditEntryRepository.findAllByOrderByChangedAtDesc();
    }

    public List<AuditEntry> findForEntity(String entityId) {
        return auditEntryRepository.findByEntityIdOrderByChangedAtDesc(entityId);
    }

    private static String text(Object value) {
        return value == null ? null : value.toString();
    }
}
