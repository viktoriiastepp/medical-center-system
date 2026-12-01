package com.medicalcenter.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.medicalcenter.TestData;
import com.medicalcenter.dto.AppointmentRequest;
import com.medicalcenter.exception.AppointmentConflictException;
import com.medicalcenter.exception.InvalidOperationException;
import com.medicalcenter.exception.UnauthorizedActionException;
import com.medicalcenter.model.Appointment;
import com.medicalcenter.model.AppointmentStatus;
import com.medicalcenter.repository.AppointmentRepository;
import com.medicalcenter.repository.PatientRepository;
import com.medicalcenter.repository.SpecialistRepository;
import com.medicalcenter.service.notification.NotificationSender;
import java.time.LocalDateTime;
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
class AppointmentServiceTest {

    static final LocalDateTime TEN_AM = LocalDateTime.of(2026, 12, 1, 10, 0);

    @Mock AppointmentRepository appointmentRepository;
    @Mock PatientRepository patientRepository;
    @Mock SpecialistRepository specialistRepository;
    @Mock NotificationSender notificationSender;

    AppointmentService service;

    @BeforeEach
    void setUp() {
        service = new AppointmentService(appointmentRepository, patientRepository, specialistRepository,
                notificationSender, new AccessControlService(), TestData.CLOCK);
        when(patientRepository.findByCode("PAT-0001")).thenReturn(Optional.of(TestData.john()));
        when(specialistRepository.findById(1L)).thenReturn(Optional.of(TestData.brown()));
        when(appointmentRepository.save(any(Appointment.class))).thenAnswer(inv -> inv.getArgument(0));
        when(appointmentRepository.count()).thenReturn(0L);
    }

    private AppointmentRequest booking(LocalDateTime start) {
        return new AppointmentRequest("PAT-0001", 1L, start, 45, "Initial consultation", true);
    }

    private void existing(Appointment... appointments) {
        when(appointmentRepository.findBySpecialistIdAndStatusIn(eq(1L), anyCollection()))
                .thenReturn(List.of(appointments));
    }

    @Test
    void create_savesWhenSlotFree() {
        existing();

        Appointment saved = service.create(booking(TEN_AM), TestData.receptionist());

        assertEquals("APT-1001", saved.getCode());
        assertEquals(AppointmentStatus.CONFIRMED, saved.getStatus());
        assertEquals(TEN_AM.plusMinutes(45), saved.getEndTime());
    }

    @Test
    void create_rejectsOverlapSameSpecialist() {
        existing(TestData.appointment(10L, "APT-1001", TEN_AM, 45, AppointmentStatus.CONFIRMED));

        AppointmentConflictException ex = assertThrows(AppointmentConflictException.class,
                () -> service.create(booking(TEN_AM.plusMinutes(30)), TestData.receptionist()));
        assertTrue(ex.getMessage().contains("APT-1001"));
        verify(appointmentRepository, never()).save(any());
    }

    @Test
    void create_allowsBackToBackSlots() {
        existing(TestData.appointment(10L, "APT-1001", TEN_AM, 45, AppointmentStatus.CONFIRMED));

        Appointment saved = service.create(booking(TEN_AM.plusMinutes(45)), TestData.receptionist());

        assertNotNull(saved);
    }

    @Test
    void create_ignoresCancelledAppointmentsWhenCheckingConflicts() {
        existing(TestData.appointment(10L, "APT-1001", TEN_AM, 45, AppointmentStatus.CANCELLED));

        assertDoesNotThrow(() -> service.create(booking(TEN_AM), TestData.receptionist()));
    }

    @Test
    void create_rejectsStartTimeInThePast() {
        existing();

        assertThrows(InvalidOperationException.class,
                () -> service.create(booking(TestData.NOW.minusDays(1)), TestData.receptionist()));
    }

    @Test
    void create_rejectsUserOutsideReception() {
        assertThrows(UnauthorizedActionException.class,
                () -> service.create(booking(TEN_AM), TestData.podiatrist()));
    }

    @Test
    void reschedule_ignoresTheAppointmentBeingMoved() {
        Appointment current = TestData.appointment(10L, "APT-1001", TEN_AM, 45, AppointmentStatus.CONFIRMED);
        when(appointmentRepository.findByCode("APT-1001")).thenReturn(Optional.of(current));
        existing(current);

        Appointment moved = service.reschedule("APT-1001", TEN_AM.plusMinutes(15), 45, TestData.receptionist());

        assertEquals(TEN_AM.plusMinutes(15), moved.getStartTime());
    }

    @Test
    void reschedule_rejectsConflictWithAnotherAppointment() {
        Appointment current = TestData.appointment(10L, "APT-1001", TEN_AM, 45, AppointmentStatus.CONFIRMED);
        Appointment other = TestData.appointment(11L, "APT-1002", TEN_AM.plusHours(2), 45, AppointmentStatus.PENDING);
        when(appointmentRepository.findByCode("APT-1001")).thenReturn(Optional.of(current));
        existing(current, other);

        assertThrows(AppointmentConflictException.class,
                () -> service.reschedule("APT-1001", TEN_AM.plusHours(2).plusMinutes(10), 30, TestData.receptionist()));
    }

    @Test
    void changeStatus_rejectsChangesToCancelledAppointment() {
        when(appointmentRepository.findByCode("APT-1001")).thenReturn(Optional.of(
                TestData.appointment(10L, "APT-1001", TEN_AM, 45, AppointmentStatus.CANCELLED)));

        assertThrows(InvalidOperationException.class,
                () -> service.changeStatus("APT-1001", AppointmentStatus.CONFIRMED, TestData.receptionist()));
    }

    @Test
    void sendReminder_logsMessageForConfirmedAppointment() {
        Appointment appointment = TestData.appointment(10L, "APT-1001", TEN_AM, 45, AppointmentStatus.CONFIRMED);
        when(appointmentRepository.findByCode("APT-1001")).thenReturn(Optional.of(appointment));

        Appointment result = service.sendReminder("APT-1001", TestData.receptionist());

        verify(notificationSender).send(eq(appointment), contains("John Smith"));
        assertTrue(result.isReminderSent());
    }

    @Test
    void sendReminder_skipsCancelledAppointment() {
        when(appointmentRepository.findByCode("APT-1001")).thenReturn(Optional.of(
                TestData.appointment(10L, "APT-1001", TEN_AM, 45, AppointmentStatus.CANCELLED)));

        assertThrows(InvalidOperationException.class, () -> service.sendReminder("APT-1001", TestData.receptionist()));
        verify(notificationSender, never()).send(any(), anyString());
    }

    @Test
    void sendDueReminders_remindsEveryAppointmentInTheNext24Hours() {
        Appointment a = TestData.appointment(10L, "APT-1001", TEN_AM, 45, AppointmentStatus.CONFIRMED);
        Appointment b = TestData.appointment(11L, "APT-1002", TEN_AM.plusHours(1), 45, AppointmentStatus.PENDING);
        when(appointmentRepository.findByReminderSentFalseAndStatusInAndStartTimeBetween(anyCollection(), any(), any()))
                .thenReturn(List.of(a, b));

        int sent = service.sendDueReminders();

        assertEquals(2, sent);
        verify(notificationSender, times(2)).send(any(), anyString());
    }
}
