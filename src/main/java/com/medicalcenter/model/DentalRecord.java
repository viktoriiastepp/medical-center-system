package com.medicalcenter.model;

import jakarta.persistence.Entity;
import java.time.LocalDate;

/** Dental clinical sheet (Appendix C). */
@Entity
public class DentalRecord extends ClinicalRecord {

    private String affectedTeeth;
    private boolean xrayTaken;

    protected DentalRecord() {
    }

    public DentalRecord(LocalDate visitDate, String diagnosis, String treatmentType, String observations,
                        String treatmentPlan, String doctorNotes, String affectedTeeth, boolean xrayTaken) {
        super(visitDate, diagnosis, treatmentType, observations, treatmentPlan, doctorNotes);
        this.affectedTeeth = affectedTeeth;
        this.xrayTaken = xrayTaken;
    }

    @Override
    public SpecialtyType getSpecialty() {
        return SpecialtyType.DENTISTRY;
    }

    @Override
    public String summary() {
        return getDiagnosis() + " on teeth " + affectedTeeth;
    }

    public String getAffectedTeeth() { return affectedTeeth; }
    public void setAffectedTeeth(String affectedTeeth) { this.affectedTeeth = affectedTeeth; }
    public boolean isXrayTaken() { return xrayTaken; }
    public void setXrayTaken(boolean xrayTaken) { this.xrayTaken = xrayTaken; }
}
