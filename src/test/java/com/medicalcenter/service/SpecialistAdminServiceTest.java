package com.medicalcenter.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.medicalcenter.TestData;
import com.medicalcenter.dto.SpecialistRequest;
import com.medicalcenter.exception.DuplicateResourceException;
import com.medicalcenter.exception.InvalidOperationException;
import com.medicalcenter.exception.UnauthorizedActionException;
import com.medicalcenter.model.Specialist;
import com.medicalcenter.model.SpecialtyType;
import com.medicalcenter.model.UserAccount;
import com.medicalcenter.repository.AppointmentRepository;
import com.medicalcenter.repository.MedicalCaseRepository;
import com.medicalcenter.repository.SpecialistRepository;
import com.medicalcenter.repository.UserAccountRepository;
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
class SpecialistAdminServiceTest {

    @Mock SpecialistRepository specialists;
    @Mock UserAccountRepository users;
    @Mock MedicalCaseRepository cases;
    @Mock AppointmentRepository appointments;

    SpecialistAdminService service;

    @BeforeEach
    void setUp() {
        service = new SpecialistAdminService(specialists, users, cases, appointments, new AccessControlService());
        when(specialists.save(any(Specialist.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void create_rejectsRoleThatDoesNotMatchSpecialty() {
        when(users.findByUsername("dr.wilson")).thenReturn(Optional.of(TestData.podiatrist()));

        InvalidOperationException ex = assertThrows(InvalidOperationException.class,
                () -> service.create(new SpecialistRequest("Dr. Wilson", SpecialtyType.DENTISTRY, "dr.wilson"),
                        TestData.receptionist()));
        assertTrue(ex.getMessage().contains("PODIATRIST"));
    }

    @Test
    void create_rejectsDuplicateLinkedLogin() {
        when(users.findByUsername("dr.brown")).thenReturn(Optional.of(TestData.dentist()));
        when(specialists.findByUserAccountUsername("dr.brown"))
                .thenReturn(Optional.of(TestData.brown()));

        assertThrows(DuplicateResourceException.class,
                () -> service.create(new SpecialistRequest("Another", SpecialtyType.DENTISTRY, "dr.brown"),
                        TestData.receptionist()));
    }

    @Test
    void create_rejectsNonReception() {
        assertThrows(UnauthorizedActionException.class,
                () -> service.create(new SpecialistRequest("X", SpecialtyType.DENTISTRY, "dr.brown"),
                        TestData.finance()));
    }

    @Test
    void update_allowsRenameWhenSpecialistHasCases() {
        Specialist brown = TestData.brown();
        when(specialists.findById(1L)).thenReturn(Optional.of(brown));
        when(users.findByUsername("dr.brown")).thenReturn(Optional.of(TestData.dentist()));
        when(specialists.findByUserAccountUsername("dr.brown")).thenReturn(Optional.of(brown));
        when(cases.existsBySpecialistId(1L)).thenReturn(true);
        when(appointments.existsBySpecialistId(1L)).thenReturn(true);

        Specialist updated = service.update(1L,
                new SpecialistRequest("Dr. Michael Brown Jr.", SpecialtyType.DENTISTRY, "dr.brown"),
                TestData.receptionist());

        assertEquals("Dr. Michael Brown Jr.", updated.getName());
        assertEquals(SpecialtyType.DENTISTRY, updated.getSpecialty());
    }

    @Test
    void update_rejectsSpecialtyChangeWhenSpecialistHasCases() {
        Specialist brown = TestData.brown();
        UserAccount wilson = TestData.podiatrist();
        when(specialists.findById(1L)).thenReturn(Optional.of(brown));
        when(users.findByUsername("dr.wilson")).thenReturn(Optional.of(wilson));
        when(cases.existsBySpecialistId(1L)).thenReturn(true);
        when(appointments.existsBySpecialistId(1L)).thenReturn(false);

        InvalidOperationException ex = assertThrows(InvalidOperationException.class,
                () -> service.update(1L,
                        new SpecialistRequest("Dr. Michael Brown", SpecialtyType.PODIATRY, "dr.wilson"),
                        TestData.receptionist()));
        assertTrue(ex.getMessage().toLowerCase().contains("cases")
                || ex.getMessage().toLowerCase().contains("appointments"));
        verify(specialists, never()).save(any());
    }

    @Test
    void update_rejectsLoginChangeWhenSpecialistHasAppointments() {
        Specialist brown = TestData.brown();
        UserAccount other = TestData.user(9L, "dr.other", com.medicalcenter.model.Role.DENTIST);
        when(specialists.findById(1L)).thenReturn(Optional.of(brown));
        when(users.findByUsername("dr.other")).thenReturn(Optional.of(other));
        when(cases.existsBySpecialistId(1L)).thenReturn(false);
        when(appointments.existsBySpecialistId(1L)).thenReturn(true);

        assertThrows(InvalidOperationException.class,
                () -> service.update(1L,
                        new SpecialistRequest("Dr. Michael Brown", SpecialtyType.DENTISTRY, "dr.other"),
                        TestData.receptionist()));
        verify(specialists, never()).save(any());
    }

    @Test
    void update_allowsSpecialtyChangeWhenNoCasesOrAppointments() {
        Specialist brown = TestData.brown();
        UserAccount wilson = TestData.podiatrist();
        when(specialists.findById(1L)).thenReturn(Optional.of(brown));
        when(users.findByUsername("dr.wilson")).thenReturn(Optional.of(wilson));
        when(specialists.findByUserAccountUsername("dr.wilson")).thenReturn(Optional.empty());
        when(cases.existsBySpecialistId(1L)).thenReturn(false);
        when(appointments.existsBySpecialistId(1L)).thenReturn(false);

        Specialist updated = service.update(1L,
                new SpecialistRequest("Dr. Michael Brown", SpecialtyType.PODIATRY, "dr.wilson"),
                TestData.receptionist());

        assertEquals(SpecialtyType.PODIATRY, updated.getSpecialty());
        assertEquals("dr.wilson", updated.getUserAccount().getUsername());
    }

    @Test
    void departments_listsSpecialtyTypes() {
        assertEquals(2, service.departments().size());
        assertTrue(service.departments().contains(SpecialtyType.DENTISTRY));
        assertTrue(service.departments().contains(SpecialtyType.PODIATRY));
    }
}
