package com.medicalcenter.service;

import com.medicalcenter.dto.LockStatusResponse;
import com.medicalcenter.exception.RecordLockedException;
import com.medicalcenter.exception.UnauthorizedActionException;
import com.medicalcenter.model.RecordLock;
import com.medicalcenter.repository.RecordLockRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Only one user can edit a patient record at a time (Appendix G).
 * A unique patientId column stops two insert races. {@code @Version} on RecordLock stops two
 * users both renewing an expired lock at once (optimistic locking → 409).
 * Other users can still read the record while it is locked.
 */
@Service
public class RecordLockService {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

    private final RecordLockRepository lockRepository;
    private final Clock clock;
    private final Duration timeout;

    public RecordLockService(RecordLockRepository lockRepository, Clock clock,
                             @Value("${app.lock.timeout-minutes:15}") long timeoutMinutes) {
        this.lockRepository = lockRepository;
        this.clock = clock;
        this.timeout = Duration.ofMinutes(timeoutMinutes);
    }

    @Transactional
    public RecordLock acquire(Long patientId, String username) {
        LocalDateTime now = LocalDateTime.now(clock);
        Optional<RecordLock> existing = lockRepository.findByPatientId(patientId);
        if (existing.isPresent()) {
            RecordLock lock = existing.get();
            if (!lock.isExpired(now) && !lock.isHeldBy(username)) {
                throw lockedBy(lock);
            }
            // Expired lock, or the same user asking again: take it over and restart the timer.
            lock.renew(username, now, now.plus(timeout));
            try {
                return lockRepository.saveAndFlush(lock);
            } catch (OptimisticLockingFailureException raceLost) {
                // Another request renewed this expired lock at the same moment.
                throw new RecordLockedException("This patient's record is currently being edited by another user. "
                        + "Please wait until the record becomes available.");
            }
        }
        try {
            return lockRepository.saveAndFlush(new RecordLock(patientId, username, now, now.plus(timeout)));
        } catch (DataAccessException raceLost) {
            // Another request created a lock for this patient at the same moment.
            throw new RecordLockedException("This patient's record is currently being edited by another user. "
                    + "Please wait until the record becomes available.");
        }
    }

    @Transactional
    public void release(Long patientId, String username) {
        Optional<RecordLock> existing = lockRepository.findByPatientId(patientId);
        if (existing.isEmpty()) {
            return;
        }
        RecordLock lock = existing.get();
        if (!lock.isHeldBy(username) && !lock.isExpired(LocalDateTime.now(clock))) {
            throw new UnauthorizedActionException("Only " + lock.getLockedBy() + " can release this lock");
        }
        lockRepository.delete(lock);
    }

    /** Called before any edit: the caller must hold a lock that has not expired. */
    @Transactional(readOnly = true)
    public void assertHeldBy(Long patientId, String username) {
        LocalDateTime now = LocalDateTime.now(clock);
        RecordLock lock = lockRepository.findByPatientId(patientId)
                .filter(l -> !l.isExpired(now))
                .orElseThrow(() -> new RecordLockedException(
                        "Request edit access to this patient's record before making changes"));
        if (!lock.isHeldBy(username)) {
            throw lockedBy(lock);
        }
    }

    @Transactional(readOnly = true)
    public LockStatusResponse status(Long patientId) {
        LocalDateTime now = LocalDateTime.now(clock);
        return lockRepository.findByPatientId(patientId)
                .filter(l -> !l.isExpired(now))
                .map(l -> new LockStatusResponse(patientId, true, l.getLockedBy(), l.getLockedAt(), l.getExpiresAt()))
                .orElse(new LockStatusResponse(patientId, false, null, null, null));
    }

    private RecordLockedException lockedBy(RecordLock lock) {
        return new RecordLockedException("This patient's record is currently being edited by " + lock.getLockedBy()
                + " until " + TIME.format(lock.getExpiresAt()) + ". Please wait until the record becomes available."
                + " You can still view it read-only.");
    }
}
