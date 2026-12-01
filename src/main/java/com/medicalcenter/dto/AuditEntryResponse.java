package com.medicalcenter.dto;

import com.medicalcenter.model.AuditEntry;
import java.time.LocalDateTime;

public record AuditEntryResponse(Long id, String entityType, String entityId, String field, String oldValue,
                                 String newValue, String changedBy, LocalDateTime changedAt) {

    public static AuditEntryResponse from(AuditEntry a) {
        return new AuditEntryResponse(a.getId(), a.getEntityType(), a.getEntityId(), a.getField(), a.getOldValue(),
                a.getNewValue(), a.getChangedBy(), a.getChangedAt());
    }
}
