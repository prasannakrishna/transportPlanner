package com.bhagwat.scm.transportPlanner.service;

import com.bhagwat.scm.transportPlanner.entity.TransportPlan;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class PlanCreatedPayloadTest {

    @Test void aPlanWithMissingOptionalFieldsStillProducesItsEvent() {
        TransportPlan p = new TransportPlan();
        p.setPlanId("PLAN-1");
        Map<String, Object> m = assertDoesNotThrow(() -> TransportPlanService.planCreatedPayload(p));
        assertEquals("PLAN-1", m.get("planId"));
        assertNull(m.get("planNumber"));
        assertEquals("", m.get("carrierId"));
        assertEquals(List.of(), m.get("rtsIds"));
    }

    @Test void theRtsListIsSplitAndPlanNumberAppearsOnce() {
        TransportPlan p = new TransportPlan();
        p.setPlanId("PLAN-2");
        p.setPlanNumber("TP-2026-0001");
        p.setRtsIds("RTS-1,RTS-2");
        Map<String, Object> m = TransportPlanService.planCreatedPayload(p);
        assertEquals(List.of("RTS-1", "RTS-2"), m.get("rtsIds"));
        assertEquals("TP-2026-0001", m.get("planNumber"));
        assertEquals(6, m.size());
    }
}
