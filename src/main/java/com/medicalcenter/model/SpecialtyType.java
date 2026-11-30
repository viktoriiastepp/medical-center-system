package com.medicalcenter.model;

/** Specialties offered by the center. The prefix builds case IDs such as DEN-001. */
public enum SpecialtyType {
    DENTISTRY("DEN", Role.DENTIST),
    PODIATRY("POD", Role.PODIATRIST);

    private final String casePrefix;
    private final Role specialistRole;

    SpecialtyType(String casePrefix, Role specialistRole) {
        this.casePrefix = casePrefix;
        this.specialistRole = specialistRole;
    }

    public String getCasePrefix() {
        return casePrefix;
    }

    public Role getSpecialistRole() {
        return specialistRole;
    }
}
