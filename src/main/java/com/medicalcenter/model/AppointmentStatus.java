package com.medicalcenter.model;

/** Appointment lifecycle. CANCELLED, COMPLETED and MISSED are final. */
public enum AppointmentStatus {
    PENDING, CONFIRMED, COMPLETED, CANCELLED, MISSED;

    public boolean isFinal() {
        return this == COMPLETED || this == CANCELLED || this == MISSED;
    }

    /** Only active appointments block a specialist's time. */
    public boolean blocksTime() {
        return this == PENDING || this == CONFIRMED;
    }
}
