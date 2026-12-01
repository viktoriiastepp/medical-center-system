package com.medicalcenter.dto;

import java.time.LocalDateTime;

/** Lock worksheet (Appendix G). */
public record LockStatusResponse(Long patientId, boolean locked, String lockedBy, LocalDateTime lockStart,
                                 LocalDateTime lockExpiry) {
}
