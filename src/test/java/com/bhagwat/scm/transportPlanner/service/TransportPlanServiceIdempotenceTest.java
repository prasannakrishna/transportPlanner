package com.bhagwat.scm.transportPlanner.service;

import com.bhagwat.scm.transportPlanner.entity.TransportPlan;
import com.bhagwat.scm.transportPlanner.enums.TransportPlanStatus;
import com.bhagwat.scm.transportPlanner.repository.TransportPlanRepository;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

/** rts.created can arrive twice; a booking that already has a plan (not a cancelled one) is not planned again. */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class TransportPlanServiceIdempotenceTest {
    @Mock TransportPlanRepository planRepository;
    @Mock com.bhagwat.scm.transportPlanner.kafka.TransportPlanKafkaProducer kafkaProducer;
    @InjectMocks TransportPlanService service;

    private static TransportPlan plan(TransportPlanStatus s) { TransportPlan p = new TransportPlan(); p.setStatus(s); return p; }

    @Test
    void anRtsWithAPlannedOrActivePlanHasALivePlan() {
        when(planRepository.findByRtsId("r1")).thenReturn(List.of(plan(TransportPlanStatus.PLANNED)));
        when(planRepository.findByRtsId("r2")).thenReturn(List.of(plan(TransportPlanStatus.ACTIVE)));
        assertTrue(service.hasLivePlan("r1"));
        assertTrue(service.hasLivePlan("r2"));
    }

    @Test
    void anRtsWithNoPlanOrOnlyACancelledOneCanBePlanned() {
        when(planRepository.findByRtsId("r3")).thenReturn(List.of());
        when(planRepository.findByRtsId("r4")).thenReturn(List.of(plan(TransportPlanStatus.CANCELLED)));
        assertFalse(service.hasLivePlan("r3"));
        assertFalse(service.hasLivePlan("r4"), "a cancelled plan is replaced by a new one");
    }

    private TransportPlan stored(String id, TransportPlanStatus s) {
        TransportPlan p = plan(s);
        p.setPlanId(id);
        p.setPlanNumber("TP-" + id);
        when(planRepository.findById(id)).thenReturn(java.util.Optional.of(p));
        when(planRepository.save(org.mockito.ArgumentMatchers.any())).thenAnswer(i -> i.getArgument(0));
        return p;
    }

    @Test
    void aPlannedPlanCanBeCancelledAndThenTheBookingCanBePlannedAgain() {
        TransportPlan p = stored("a", TransportPlanStatus.PLANNED);
        when(planRepository.findByRtsId("r5")).thenReturn(List.of(p));
        assertTrue(service.hasLivePlan("r5"));
        service.cancelPlan("a");
        assertEquals(TransportPlanStatus.CANCELLED, p.getStatus());
        assertFalse(service.hasLivePlan("r5"), "once cancelled, the booking has no live plan and is planned again");
    }

    @Test
    void aPlanThatHasStartedOrFinishedCannotBeCancelled() {
        for (TransportPlanStatus s : new TransportPlanStatus[]{TransportPlanStatus.ACTIVE, TransportPlanStatus.COMPLETED, TransportPlanStatus.CANCELLED}) {
            TransportPlan p = stored("b" + s, s);
            assertThrows(IllegalStateException.class, () -> service.cancelPlan("b" + s));
            assertEquals(s, p.getStatus(), "refused, nothing changed");
        }
    }
}
