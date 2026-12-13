package com.bhagwat.scm.transportPlanner.service;

import java.time.Year;
import java.util.function.LongSupplier;
import java.util.function.Predicate;

/**
 * Hands out plan numbers (TP-2026-00007). A number is the next one after the plans already stored, and no two callers are ever given the same one: the listener that
 * plans a booking runs on several threads at once, and numbering by "count of plans + 1" gave three simultaneous bookings the same number, so two of them failed
 * on the unique plan_number. Handing out is serialised, a number that is already stored (a plan deleted earlier left a gap, or another instance wrote one) is
 * skipped, and a number once given out is not given again even before its plan is saved. This holds for one running planner; several instances would need a database
 * sequence.
 */
final class PlanNumbers {
    private final LongSupplier storedCount;
    private final Predicate<String> exists;
    private int year = -1;
    private long last;

    PlanNumbers(LongSupplier storedCount, Predicate<String> exists) {
        this.storedCount = storedCount;
        this.exists = exists;
    }

    synchronized String next() {
        int now = Year.now().getValue();
        if (now != year) { year = now; last = 0; }
        long n = Math.max(last, storedCount.getAsLong()) + 1;
        String number = format(year, n);
        while (exists.test(number)) number = format(year, ++n);
        last = n;
        return number;
    }

    static String format(int year, long n) { return String.format("TP-%d-%05d", year, n); }
}
