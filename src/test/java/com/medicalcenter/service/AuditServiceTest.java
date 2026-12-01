package com.medicalcenter.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.medicalcenter.TestData;
import com.medicalcenter.model.AuditEntry;
import com.medicalcenter.repository.AuditEntryRepository;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AuditServiceTest {

    @Mock AuditEntryRepository auditEntryRepository;

    @Test
    void record_storesWhoChangedWhatAndWhen() {
        when(auditEntryRepository.save(any(AuditEntry.class))).thenAnswer(inv -> inv.getArgument(0));
        AuditService service = new AuditService(auditEntryRepository, TestData.CLOCK);

        AuditEntry entry = service.record("MedicalCase", "DEN-001", "actualCost", new BigDecimal("200.00"),
                new BigDecimal("180.00"), TestData.dentist());

        assertEquals("dr.brown", entry.getChangedBy());
        assertEquals("200.00", entry.getOldValue());
        assertEquals("180.00", entry.getNewValue());
        assertEquals(TestData.NOW, entry.getChangedAt());
    }
}
