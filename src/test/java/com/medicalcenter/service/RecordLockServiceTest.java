package com.medicalcenter.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.medicalcenter.TestData;
import com.medicalcenter.dto.LockStatusResponse;
import com.medicalcenter.exception.RecordLockedException;
import com.medicalcenter.exception.UnauthorizedActionException;
import com.medicalcenter.model.RecordLock;
import com.medicalcenter.repository.RecordLockRepository;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;

/** Appendix G: Dr. Brown locks at 10:00 until 10:15; Dr. Wilson has to wait. */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class RecordLockServiceTest {

    @Mock RecordLockRepository lockRepository;

    RecordLockService service;

    @BeforeEach
    void setUp() {
        service = new RecordLockService(lockRepository, TestData.CLOCK, 15);
        when(lockRepository.save(any(RecordLock.class))).thenAnswer(inv -> inv.getArgument(0));
        when(lockRepository.saveAndFlush(any(RecordLock.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    private void existingLock(String user, int minutesUntilExpiry) {
        RecordLock lock = new RecordLock(1L, user, TestData.NOW.minusMinutes(5), TestData.NOW.plusMinutes(minutesUntilExpiry));
        when(lockRepository.findByPatientId(1L)).thenReturn(Optional.of(lock));
    }

    @Test
    void acquire_succeedsWhenRecordFree() {
        when(lockRepository.findByPatientId(1L)).thenReturn(Optional.empty());

        RecordLock lock = service.acquire(1L, "dr.brown");

        assertEquals("dr.brown", lock.getLockedBy());
        assertEquals(TestData.NOW.plusMinutes(15), lock.getExpiresAt());
    }

    @Test
    void acquire_throwsWhenHeldByAnotherUser() {
        existingLock("dr.brown", 10);

        RecordLockedException ex = assertThrows(RecordLockedException.class, () -> service.acquire(1L, "dr.wilson"));
        assertTrue(ex.getMessage().contains("dr.brown"));
    }

    @Test
    void acquire_succeedsWhenPreviousLockExpired() {
        existingLock("dr.brown", -1);

        RecordLock lock = service.acquire(1L, "dr.wilson");

        assertEquals("dr.wilson", lock.getLockedBy());
        assertEquals(TestData.NOW.plusMinutes(15), lock.getExpiresAt());
    }

    @Test
    void acquire_sameUserRenewsTheirLock() {
        existingLock("dr.brown", 2);

        RecordLock lock = service.acquire(1L, "dr.brown");

        assertEquals(TestData.NOW.plusMinutes(15), lock.getExpiresAt());
    }

    @Test
    void acquire_turnsDatabaseRaceIntoRecordLockedException() {
        when(lockRepository.findByPatientId(1L)).thenReturn(Optional.empty());
        when(lockRepository.saveAndFlush(any(RecordLock.class)))
                .thenThrow(new DataIntegrityViolationException("unique constraint"));

        assertThrows(RecordLockedException.class, () -> service.acquire(1L, "dr.wilson"));
    }

    @Test
    void acquire_turnsOptimisticLockOnExpiredTakeoverIntoRecordLockedException() {
        existingLock("dr.brown", -1);
        when(lockRepository.saveAndFlush(any(RecordLock.class)))
                .thenThrow(new OptimisticLockingFailureException("version conflict"));

        assertThrows(RecordLockedException.class, () -> service.acquire(1L, "dr.wilson"));
    }

    @Test
    void release_allowsNextUser() {
        existingLock("dr.brown", 10);

        service.release(1L, "dr.brown");

        verify(lockRepository).delete(any(RecordLock.class));
    }

    @Test
    void release_rejectsUserWhoDoesNotHoldIt() {
        existingLock("dr.brown", 10);

        assertThrows(UnauthorizedActionException.class, () -> service.release(1L, "dr.wilson"));
        verify(lockRepository, never()).delete(any());
    }

    @Test
    void assertHeldBy_throwsWhenNobodyHasRequestedTheLock() {
        when(lockRepository.findByPatientId(1L)).thenReturn(Optional.empty());

        assertThrows(RecordLockedException.class, () -> service.assertHeldBy(1L, "dr.brown"));
    }

    @Test
    void assertHeldBy_throwsWhenOwnLockHasExpired() {
        existingLock("dr.brown", -1);

        assertThrows(RecordLockedException.class, () -> service.assertHeldBy(1L, "dr.brown"));
    }

    @Test
    void status_showsWhoHoldsTheLockAndUntilWhen() {
        existingLock("dr.brown", 10);

        LockStatusResponse status = service.status(1L);

        assertTrue(status.locked());
        assertEquals("dr.brown", status.lockedBy());
        assertEquals(TestData.NOW.plusMinutes(10), status.lockExpiry());
    }
}
