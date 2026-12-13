package com.bhagwat.scm.transportPlanner.service;

import com.bhagwat.scm.transportPlanner.entity.TransportPlan;
import com.bhagwat.scm.transportPlanner.entity.TransportPlanLeg;
import org.junit.jupiter.api.Test;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

/** The booked dates reach the plan and its legs; a missing or odd date stays empty rather than being made up. */
class PlanDatesTest {
    @Test
    void aBookedDateBecomesTheStartOfThatDay() {
        assertEquals(LocalDateTime.of(2026, 12, 14, 0, 0), TransportPlanService.dayOf("2026-12-14"));
        assertEquals(LocalDateTime.of(2026, 12, 14, 0, 0), TransportPlanService.dayOf("2026-12-14T10:00:00"));
        assertNull(TransportPlanService.dayOf(null));
        assertNull(TransportPlanService.dayOf("soon"));
    }

    @Test
    void theFirstLegIsPickedUpWhenThePlanStartsAndTheLastIsDeliveredWhenItEnds() {
        TransportPlanLeg a = new TransportPlanLeg(), b = new TransportPlanLeg();
        TransportPlan plan = TransportPlan.builder().legs(new ArrayList<>(List.of(a, b)))
                .plannedStartDateTime(LocalDateTime.of(2026, 12, 14, 0, 0)).plannedEndDateTime(LocalDateTime.of(2026, 12, 15, 0, 0)).build();
        TransportPlanService.stampLegDates(plan);
        assertEquals(plan.getPlannedStartDateTime(), a.getPlannedPickupDateTime());
        assertNull(a.getPlannedDeliveryDateTime());
        assertNull(b.getPlannedPickupDateTime());
        assertEquals(plan.getPlannedEndDateTime(), b.getPlannedDeliveryDateTime());
    }

    @Test
    void aPlanWithNoDatesLeavesTheLegsWithNone() {
        TransportPlanLeg a = new TransportPlanLeg();
        TransportPlanService.stampLegDates(TransportPlan.builder().legs(new ArrayList<>(List.of(a))).build());
        assertNull(a.getPlannedPickupDateTime());
        assertNull(a.getPlannedDeliveryDateTime());
    }
}
