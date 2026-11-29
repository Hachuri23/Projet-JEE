package fr.projetjee.supervisor;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ForkManagerConcurrencyTest {

    @Test
    void shouldGrantSharedForksToOnlyOnePhilosopher() throws Exception {
        ForkManager forkManager = new ForkManager();
        int philosopherCount = 30;
        ExecutorService executor = Executors.newFixedThreadPool(philosopherCount);
        CountDownLatch ready = new CountDownLatch(philosopherCount);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger granted = new AtomicInteger();
        List<Future<?>> tasks = new ArrayList<>();

        try {
            for (long philosopherId = 1; philosopherId <= philosopherCount; philosopherId++) {
                long id = philosopherId;
                tasks.add(executor.submit(() -> {
                    ready.countDown();
                    start.await();

                    if (forkManager.reserve(id, 4, 5)) {
                        granted.incrementAndGet();
                    }

                    return null;
                }));
            }

            assertTrue(ready.await(5, TimeUnit.SECONDS));
            start.countDown();

            for (Future<?> task : tasks) {
                task.get(5, TimeUnit.SECONDS);
            }

            assertEquals(1, granted.get());
            assertEquals(2, forkManager.getReservations().size());
        } finally {
            executor.shutdownNow();
        }
    }
}