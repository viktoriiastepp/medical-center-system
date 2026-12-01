package com.medicalcenter.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.medicalcenter.TestData;
import com.medicalcenter.dto.PatientRequest;
import com.medicalcenter.exception.DuplicateResourceException;
import com.medicalcenter.exception.PatientNotFoundException;
import com.medicalcenter.exception.RecordLockedException;
import com.medicalcenter.exception.UnauthorizedActionException;
import com.medicalcenter.model.Patient;
import com.medicalcenter.repository.PatientRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PatientServiceTest {

    @Mock PatientRepository patientRepository;
    @Mock RecordLockService recordLockService;

    PatientService patientService;

    @BeforeEach
    void setUp() {
        patientService = new PatientService(patientRepository, recordLockService, new AccessControlService(), TestData.CLOCK);
        when(patientRepository.save(any(Patient.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    private PatientRequest request(String email) {
        return new PatientRequest("Anna", "Lopez", LocalDate.of(1992, 4, 1), "+34 611 111 111", email,
                "Madrid", "Luis Lopez", null);
    }

    @Test
    void register_generatesSequentialCode() {
        // Arrange
        when(patientRepository.count()).thenReturn(3L);
        when(patientRepository.existsByEmailIgnoreCase("anna@example.com")).thenReturn(false);
        // Act
        Patient saved = patientService.register(request("anna@example.com"), TestData.receptionist());
        // Assert
        assertEquals("PAT-0004", saved.getCode());
        assertEquals(LocalDate.of(2026, 11, 30), saved.getRegistrationDate());
    }

    @Test
    void register_rejectsDuplicateEmail() {
        when(patientRepository.existsByEmailIgnoreCase("john@example.com")).thenReturn(true);

        assertThrows(DuplicateResourceException.class,
                () -> patientService.register(request("john@example.com"), TestData.receptionist()));
        verify(patientRepository, never()).save(any());
    }

    @Test
    void register_rejectsUserWhoIsNotReceptionOrAdmin() {
        assertThrows(UnauthorizedActionException.class,
                () -> patientService.register(request("anna@example.com"), TestData.dentist()));
        verify(patientRepository, never()).save(any());
    }

    @Test
    void findByCode_throwsWhenIdUnknown() {
        when(patientRepository.findByCode("PAT-9999")).thenReturn(Optional.empty());

        PatientNotFoundException ex = assertThrows(PatientNotFoundException.class,
                () -> patientService.findByCode("PAT-9999"));
        assertTrue(ex.getMessage().contains("PAT-9999"));
    }

    @Test
    void search_returnsEmptyListWhenNoMatch() {
        when(patientRepository
                .findByFirstNameContainingIgnoreCaseOrLastNameContainingIgnoreCaseOrCodeContainingIgnoreCase("zzz", "zzz", "zzz"))
                .thenReturn(List.of());

        assertTrue(patientService.search("zzz").isEmpty());
    }

    @Test
    void update_requiresTheRecordLock() {
        Patient john = TestData.john();
        when(patientRepository.findByCode("PAT-0001")).thenReturn(Optional.of(john));
        doThrow(new RecordLockedException("locked by dr.wilson"))
                .when(recordLockService).assertHeldBy(1L, "reception");

        assertThrows(RecordLockedException.class,
                () -> patientService.update("PAT-0001", request("john@example.com"), TestData.receptionist()));
        verify(patientRepository, never()).save(any());
    }

    @Test
    void update_changesDetailsWhenLockHeld() {
        Patient john = TestData.john();
        when(patientRepository.findByCode("PAT-0001")).thenReturn(Optional.of(john));

        Patient updated = patientService.update("PAT-0001", request("john@example.com"), TestData.receptionist());

        assertEquals("Anna", updated.getFirstName());
        verify(recordLockService).assertHeldBy(1L, "reception");
    }
}
