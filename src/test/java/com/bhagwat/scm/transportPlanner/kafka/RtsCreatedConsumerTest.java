package com.bhagwat.scm.transportPlanner.kafka;

import com.bhagwat.scm.transportPlanner.service.ContractBasedPlanningService;
import com.bhagwat.scm.transportPlanner.service.TransportPlanService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class RtsCreatedConsumerTest {

    TransportPlanService plans = mock(TransportPlanService.class);
    RtsCreatedConsumer consumer;

    @BeforeEach
    void setUp() {
        consumer = new RtsCreatedConsumer(plans, mock(ContractBasedPlanningService.class));
        ReflectionTestUtils.setField(consumer, "planningMode", "IMMEDIATE");
    }

    @Test
    void anRtsEventCreatesItsPlan() {
        consumer.onRtsCreated("{\"rtsId\":\"R1\",\"carrierId\":\"C1\"}");
        verify(plans).autoCreatePlanFromRts(eq("R1"), eq("C1"), any(), any(Map.class));
    }

    @Test
    void anEventWithoutRtsOrCarrierIsSkipped() {
        consumer.onRtsCreated("{\"rtsId\":\"R1\"}");
        verifyNoInteractions(plans);
    }

    @Test
    void aFailureWhilePlanningIsRethrownSoItIsRetriedAndDeadLettered() {
        doThrow(new IllegalStateException("database down")).when(plans).autoCreatePlanFromRts(any(), any(), any(), any());
        assertThrows(IllegalStateException.class, () -> consumer.onRtsCreated("{\"rtsId\":\"R1\",\"carrierId\":\"C1\"}"));
    }
}
