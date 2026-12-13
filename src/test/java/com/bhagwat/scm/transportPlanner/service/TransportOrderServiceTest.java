package com.bhagwat.scm.transportPlanner.service;

import com.bhagwat.scm.transportPlanner.entity.*;
import com.bhagwat.scm.transportPlanner.kafka.TransportPlanKafkaProducer;
import com.bhagwat.scm.transportPlanner.repository.TransportOrderRepository;
import com.bhagwat.scm.transportPlanner.repository.TransportPlanLegRepository;
import com.bhagwat.scm.transportPlanner.repository.TransportPlanRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** A transport order is made per leg of an active plan, and each of its items names the order it belongs to (the column is NOT NULL). */
class TransportOrderServiceTest {
    @Test
    void everyItemOfATransportOrderCarriesItsOrdersId() {
        TransportOrderRepository toRepo = mock(TransportOrderRepository.class);
        TransportPlanRepository planRepo = mock(TransportPlanRepository.class);
        TransportPlanKafkaProducer producer = mock(TransportPlanKafkaProducer.class);
        TransportOrderService service = new TransportOrderService(toRepo, planRepo, mock(TransportPlanLegRepository.class), producer);

        TransportPlanLeg leg = new TransportPlanLeg();
        leg.setLegId("leg-1");
        TransportPlan plan = new TransportPlan();
        plan.setPlanId("plan-1"); plan.setPlanNumber("TP-1"); plan.setCarrierId("c1");
        plan.setLegs(new ArrayList<>(List.of(leg)));
        plan.setOrders(new ArrayList<>(List.of(
                TransportPlanOrder.builder().rtsItemId("i1").skuId("S1").quantity(new BigDecimal("2")).weightKg(new BigDecimal("1.0")).build(),
                TransportPlanOrder.builder().rtsItemId("i2").skuId("S2").quantity(new BigDecimal("1")).weightKg(null).build())));
        when(planRepo.findById("plan-1")).thenReturn(Optional.of(plan));
        when(toRepo.save(any())).thenAnswer(i -> i.getArgument(0));

        List<TransportOrder> made = service.generateFromPlan("plan-1");

        assertEquals(1, made.size());
        TransportOrder to = made.get(0);
        assertNotNull(to.getToId(), "the order has its id before it is saved");
        assertEquals(2, to.getItems().size());
        for (TransportOrderItem item : to.getItems()) assertEquals(to.getToId(), item.getToId(), "item " + item.getSkuId());
        assertNull(to.getItems().get(1).getWeightKg(), "an item of unknown weight stays unknown");
        ArgumentCaptor<TransportOrder> sent = ArgumentCaptor.forClass(TransportOrder.class);
        verify(producer).publishTransportOrderCreated(sent.capture());
        assertEquals(to.getToId(), sent.getValue().getToId());
    }

    @Test
    void generatingTwiceForOnePlanReturnsTheExistingOrdersAndMakesNoMore() {
        TransportOrderRepository toRepo = mock(TransportOrderRepository.class);
        TransportPlanRepository planRepo = mock(TransportPlanRepository.class);
        TransportPlanKafkaProducer producer = mock(TransportPlanKafkaProducer.class);
        TransportOrderService service = new TransportOrderService(toRepo, planRepo, mock(TransportPlanLegRepository.class), producer);
        TransportPlan plan = new TransportPlan();
        plan.setPlanId("plan-2"); plan.setLegs(new ArrayList<>(List.of(new TransportPlanLeg())));
        when(planRepo.findById("plan-2")).thenReturn(Optional.of(plan));
        TransportOrder existing = new TransportOrder();
        existing.setToId("to-existing");
        when(toRepo.findByPlanId("plan-2")).thenReturn(List.of(existing));

        List<TransportOrder> made = service.generateFromPlan("plan-2");

        assertEquals(1, made.size());
        assertEquals("to-existing", made.get(0).getToId());
        verify(toRepo, never()).save(any());
        verifyNoInteractions(producer);
    }
}
