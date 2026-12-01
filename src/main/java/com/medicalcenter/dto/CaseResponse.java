package com.medicalcenter.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.medicalcenter.model.ApprovalStatus;
import com.medicalcenter.model.CaseStatus;
import com.medicalcenter.model.ClinicalRecord;
import com.medicalcenter.model.DentalRecord;
import com.medicalcenter.model.MedicalCase;
import com.medicalcenter.model.PodiatryRecord;
import com.medicalcenter.model.SpecialtyType;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

/** A case. The clinical record is left out for roles that may not read clinical notes. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record CaseResponse(
        String code, String patientCode, String patientName, SpecialtyType specialty, String specialistName,
        CaseStatus status, ApprovalStatus approval, BigDecimal estimatedCost, BigDecimal actualCost,
        BigDecimal costDifference, boolean clinicalRecordHidden, ClinicalRecordView clinicalRecord, String warning) {

    public static CaseResponse from(MedicalCase c, boolean showClinicalRecord) {
        return from(c, showClinicalRecord, null);
    }

    public static CaseResponse from(MedicalCase c, boolean showClinicalRecord, String warning) {
        return new CaseResponse(c.getCode(), c.getPatient().getCode(), c.getPatient().getFullName(), c.getSpecialty(),
                c.getSpecialist().getName(), c.getStatus(), c.getApproval(), c.getEstimatedCost(), c.getActualCost(),
                c.costDifference(), !showClinicalRecord,
                showClinicalRecord ? ClinicalRecordView.from(c.getClinicalRecord()) : null, warning);
    }

    public record ClinicalRecordView(
            LocalDate visitDate, String diagnosis, String treatmentType, String observations, String treatmentPlan,
            String doctorNotes, Map<String, Object> specialtyFields) {

        static ClinicalRecordView from(ClinicalRecord r) {
            Map<String, Object> extra = new LinkedHashMap<>();
            if (r instanceof DentalRecord d) {
                extra.put("affectedTeeth", d.getAffectedTeeth());
                extra.put("xrayTaken", d.isXrayTaken());
            } else if (r instanceof PodiatryRecord p) {
                extra.put("affectedArea", p.getAffectedArea());
                extra.put("gaitAssessment", p.getGaitAssessment());
                extra.put("skinAndNailCondition", p.getSkinAndNailCondition());
            }
            return new ClinicalRecordView(r.getVisitDate(), r.getDiagnosis(), r.getTreatmentType(),
                    r.getObservations(), r.getTreatmentPlan(), r.getDoctorNotes(), extra);
        }
    }
}
