package com.bhagwat.scm.transportPlanner.service;

import org.junit.jupiter.api.Test;

import java.time.Year;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;

class PlanNumbersTest {
    private final int year = Year.now().getValue();

    @Test
    void numbersFollowTheStoredPlans() {
        PlanNumbers n = new PlanNumbers(() -> 0, s -> false);
        assertEquals("TP-" + year + "-00001", n.next());
        assertEquals("TP-" + year + "-00002", n.next(), "not stored yet, but already given out: never given twice");
    }

    @Test
    void aNumberThatIsAlreadyStoredIsSkipped() {
        Set<String> stored = new HashSet<>(List.of(PlanNumbers.format(year, 3), PlanNumbers.format(year, 4)));
        PlanNumbers n = new PlanNumbers(() -> 2, stored::contains);
        assertEquals(PlanNumbers.format(year, 5), n.next(), "00003 and 00004 exist (a plan was deleted earlier, so the count is behind)");
    }

    @Test
    void manyThreadsAtOnceNeverGetTheSameNumber() throws Exception {
        PlanNumbers n = new PlanNumbers(() -> 0, s -> false);
        int threads = 16, each = 200;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch go = new CountDownLatch(1);
        Set<String> seen = Collections.newSetFromMap(new ConcurrentHashMap<>());
        List<Future<?>> fs = new java.util.ArrayList<>();
        for (int t = 0; t < threads; t++) fs.add(pool.submit(() -> { go.await(); for (int i = 0; i < each; i++) assertTrue(seen.add(n.next()), "a number was given out twice"); return null; }));
        go.countDown();
        for (Future<?> f : fs) f.get(30, TimeUnit.SECONDS);
        pool.shutdown();
        assertEquals(threads * each, seen.size());
    }
}
