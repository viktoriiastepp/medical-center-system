package com.medicalcenter.model;

import jakarta.persistence.*;
import java.time.LocalDate;

/**
 * Fields every specialty records. Each specialty extends this class with its own fields,
 * so a new specialty is added with a new subclass and no change to existing code.
 */
@Entity
@Inheritance(strategy = InheritanceType.JOINED)
public abstract class ClinicalRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private LocalDate visitDate;
    private String diagnosis;
    private String treatmentType;

    @Column(length = 2000)
    private String observations;

    @Column(length = 2000)
    private String treatmentPlan;

    @Column(length = 2000)
    private String doctorNotes;

    protected ClinicalRecord() {
    }

    protected ClinicalRecord(LocalDate visitDate, String diagnosis, String treatmentType, String observations,
                             String treatmentPlan, String doctorNotes) {
        this.visitDate = visitDate;
        this.diagnosis = diagnosis;
        this.treatmentType = treatmentType;
        this.observations = observations;
        this.treatmentPlan = treatmentPlan;
        this.doctorNotes = doctorNotes;
    }

    /** The specialty this record belongs to. */
    public abstract SpecialtyType getSpecialty();

    /** A one-line summary in this specialty's own terms. */
    public abstract String summary();

    public Long getId() { return id; }
    public LocalDate getVisitDate() { return visitDate; }
    public void setVisitDate(LocalDate visitDate) { this.visitDate = visitDate; }
    public String getDiagnosis() { return diagnosis; }
    public void setDiagnosis(String diagnosis) { this.diagnosis = diagnosis; }
    public String getTreatmentType() { return treatmentType; }
    public void setTreatmentType(String treatmentType) { this.treatmentType = treatmentType; }
    public String getObservations() { return observations; }
    public void setObservations(String observations) { this.observations = observations; }
    public String getTreatmentPlan() { return treatmentPlan; }
    public void setTreatmentPlan(String treatmentPlan) { this.treatmentPlan = treatmentPlan; }
    public String getDoctorNotes() { return doctorNotes; }
    public void setDoctorNotes(String doctorNotes) { this.doctorNotes = doctorNotes; }
}
