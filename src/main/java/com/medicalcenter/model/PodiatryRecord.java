package com.medicalcenter.model;

import jakarta.persistence.Entity;
import java.time.LocalDate;

/** Podiatry clinical sheet (Appendix D). */
@Entity
public class PodiatryRecord extends ClinicalRecord {

    private String affectedArea;
    private String gaitAssessment;
    private String skinAndNailCondition;

    protected PodiatryRecord() {
    }

    public PodiatryRecord(LocalDate visitDate, String diagnosis, String treatmentType, String observations,
                          String treatmentPlan, String doctorNotes, String affectedArea, String gaitAssessment,
                          String skinAndNailCondition) {
        super(visitDate, diagnosis, treatmentType, observations, treatmentPlan, doctorNotes);
        this.affectedArea = affectedArea;
        this.gaitAssessment = gaitAssessment;
        this.skinAndNailCondition = skinAndNailCondition;
    }

    @Override
    public SpecialtyType getSpecialty() {
        return SpecialtyType.PODIATRY;
    }

    @Override
    public String summary() {
        return getDiagnosis() + " on " + affectedArea;
    }

    public String getAffectedArea() { return affectedArea; }
    public void setAffectedArea(String affectedArea) { this.affectedArea = affectedArea; }
    public String getGaitAssessment() { return gaitAssessment; }
    public void setGaitAssessment(String gaitAssessment) { this.gaitAssessment = gaitAssessment; }
    public String getSkinAndNailCondition() { return skinAndNailCondition; }
    public void setSkinAndNailCondition(String skinAndNailCondition) { this.skinAndNailCondition = skinAndNailCondition; }
}
