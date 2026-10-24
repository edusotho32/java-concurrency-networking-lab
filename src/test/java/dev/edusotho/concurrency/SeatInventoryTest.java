package dev.edusotho.concurrency;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SeatInventoryTest {
    @Test
    void neverOversellsUnderConcurrentPressure() throws Exception {
        final SeatInventory inventory = new SeatInventory(10);
        final CountDownLatch gate = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(20);
        try {
            List<Future<ReservationResult>> futures = new ArrayList<Future<ReservationResult>>();
            for (int i = 0; i < 100; i++) {
                final String requestId = "req-" + i;
                futures.add(pool.submit(new Callable<ReservationResult>() {
                    @Override
                    public ReservationResult call() throws Exception {
                        gate.await();
                        return inventory.reserve(requestId, 1);
                    }
                }));
            }
            gate.countDown();

            int accepted = 0;
            for (Future<ReservationResult> future : futures) {
                if (future.get().isAccepted()) {
                    accepted++;
                }
            }
            assertEquals(10, accepted);
            assertEquals(0, inventory.available());
            assertEquals(100, inventory.processedRequestCount());
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void retryReplaysTheOriginalOutcomeWithoutASecondDebit() {
        SeatInventory inventory = new SeatInventory(4);
        ReservationResult first = inventory.reserve("same-key", 3);
        ReservationResult retry = inventory.reserve("same-key", 3);

        assertTrue(first.isAccepted());
        assertFalse(first.isReplay());
        assertTrue(retry.isAccepted());
        assertTrue(retry.isReplay());
        assertEquals(1, inventory.available());
        assertEquals(1, inventory.processedRequestCount());
    }

    @Test
    void rejectsReuseOfAKeyWithDifferentPayload() {
        SeatInventory inventory = new SeatInventory(10);
        inventory.reserve("same-key", 2);
        assertThrows(IllegalArgumentException.class, () -> inventory.reserve("same-key", 3));
    }
}
