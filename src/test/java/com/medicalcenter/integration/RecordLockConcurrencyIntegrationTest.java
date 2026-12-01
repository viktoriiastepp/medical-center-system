package com.medicalcenter.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.medicalcenter.exception.RecordLockedException;
import com.medicalcenter.repository.PatientRepository;
import com.medicalcenter.service.RecordLockService;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

/** "The record lock works under pressure": two users try to lock the same record at the same moment. */
@SpringBootTest
class RecordLockConcurrencyIntegrationTest {

    @Autowired RecordLockService lockService;
    @Autowired PatientRepository patientRepository;

    @Test
    void twoUsersAtOnce_onlyOneGetsTheLock() throws Exception {
        Long patientId = patientRepository.findByCode("PAT-0003").orElseThrow().getId();
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger granted = new AtomicInteger();
        AtomicInteger refused = new AtomicInteger();
        ExecutorService pool = Executors.newFixedThreadPool(2);

        for (String user : new String[] {"dr.brown", "dr.wilson"}) {
            pool.submit(() -> {
                try {
                    start.await();
                    lockService.acquire(patientId, user);
                    granted.incrementAndGet();
                } catch (RecordLockedException e) {
                    refused.incrementAndGet();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            });
        }
        start.countDown();
        pool.shutdown();
        pool.awaitTermination(10, TimeUnit.SECONDS);

        assertEquals(1, granted.get());
        assertEquals(1, refused.get());
    }
}
