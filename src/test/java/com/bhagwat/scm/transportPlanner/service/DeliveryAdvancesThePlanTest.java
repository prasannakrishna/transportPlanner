package com.bhagwat.scm.transportPlanner.service;

import com.bhagwat.scm.transportPlanner.entity.*;
import com.bhagwat.scm.transportPlanner.enums.*;
import com.bhagwat.scm.transportPlanner.kafka.TransportPlanKafkaProducer;
import com.bhagwat.scm.transportPlanner.repository.TransportOrderRepository;
import com.bhagwat.scm.transportPlanner.repository.TransportPlanLegRepository;
import com.bhagwat.scm.transportPlanner.repository.TransportPlanRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * What the shipment's milestones do above the leg. A delivery used to set the leg COMPLETED and nothing else: the transport order stayed IN_EXECUTION, the plan's orders PENDING and the
 * plan ACTIVE for ever. And a booking to a warehouse is planned with a WAREHOUSE destination, not a store.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class DeliveryAdvancesThePlanTest {
    @Mock TransportPlanRepository planRepository;
    @Mock TransportOrderRepository transportOrderRepository;
    @Mock TransportPlanLegRepository transportPlanLegRepository;
    @Mock TransportPlanKafkaProducer kafkaProducer;
    @InjectMocks TransportPlanService service;

    private TransportPlan plan;
    private TransportPlanLeg leg;
    private TransportOrder to;

    @BeforeEach
    void setUp() {
        leg = new TransportPlanLeg();
        leg.setLegId("leg-1"); leg.setStatus(LegStatus.PENDING);
        plan = new TransportPlan();
        plan.setPlanId("plan-1"); plan.setStatus(TransportPlanStatus.ACTIVE);
        plan.setLegs(new ArrayList<>(List.of(leg)));
        plan.setOrders(new ArrayList<>(List.of(TransportPlanOrder.builder().status(PlanOrderStatus.PENDING).build(), TransportPlanOrder.builder().status(PlanOrderStatus.PENDING).build())));
        to = new TransportOrder();
        to.setToId("to-1"); to.setPlanId("plan-1"); to.setLegId("leg-1"); to.setStatus(TransportOrderStatus.IN_EXECUTION); to.setTransportShipmentId("ts-1");
        when(transportOrderRepository.findByTransportShipmentId("ts-1")).thenReturn(Optional.of(to));
        when(transportPlanLegRepository.findById("leg-1")).thenReturn(Optional.of(leg));
        when(planRepository.findById("plan-1")).thenReturn(Optional.of(plan));
    }

    @Test
    void pickedStartsThePlanAndPicksItsOrders() {
        service.handleMilestoneEvent("ts-1", "PICKED", Map.of());
        assertEquals(LegStatus.IN_TRANSIT, leg.getStatus());
        assertNotNull(to.getActualPickupDateTime());
        assertNotNull(plan.getActualStartDateTime());
        assertTrue(plan.getOrders().stream().allMatch(o -> o.getStatus() == PlanOrderStatus.PICKED));
        assertEquals(TransportPlanStatus.ACTIVE, plan.getStatus());
    }

    @Test
    void deliveredCompletesTheOrderDeliversThePlansOrdersAndCompletesThePlan() {
        service.handleMilestoneEvent("ts-1", "PICKED", Map.of());
        service.handleMilestoneEvent("ts-1", "DELIVERED", Map.of());
        assertEquals(LegStatus.COMPLETED, leg.getStatus());
        assertEquals(TransportOrderStatus.COMPLETED, to.getStatus());
        assertNotNull(to.getActualDeliveryDateTime());
        assertTrue(plan.getOrders().stream().allMatch(o -> o.getStatus() == PlanOrderStatus.DELIVERED));
        assertEquals(TransportPlanStatus.COMPLETED, plan.getStatus());
        assertNotNull(plan.getActualEndDateTime());
        verify(kafkaProducer).publishPlanUpdated("plan-1", Map.of("planId", "plan-1", "status", "COMPLETED"));
    }

    @Test
    void aPlanWithAnotherLegStillToDoIsNotCompleted() {
        TransportPlanLeg second = new TransportPlanLeg();
        second.setLegId("leg-2"); second.setStatus(LegStatus.PENDING);
        plan.getLegs().add(second);
        service.handleMilestoneEvent("ts-1", "DELIVERED", Map.of());
        assertEquals(TransportOrderStatus.COMPLETED, to.getStatus());
        assertEquals(TransportPlanStatus.ACTIVE, plan.getStatus(), "the second leg is not done");
        verify(kafkaProducer, never()).publishPlanUpdated(any(), any());
    }

    @Test
    void aFailedDeliveryFailsTheOrderAndItsOrdersButLeavesThePlanForAPerson() {
        service.handleMilestoneEvent("ts-1", "DELIVERY_FAILED", Map.of());
        assertEquals(LegStatus.FAILED, leg.getStatus());
        assertEquals(TransportOrderStatus.FAILED, to.getStatus());
        assertTrue(plan.getOrders().stream().allMatch(o -> o.getStatus() == PlanOrderStatus.FAILED));
        assertEquals(TransportPlanStatus.ACTIVE, plan.getStatus());
    }

    @Test
    void aLaterMilestoneDoesNotPullADeliveredOrderBack() {
        service.handleMilestoneEvent("ts-1", "DELIVERED", Map.of());
        service.handleMilestoneEvent("ts-1", "PICKED", Map.of());
        assertTrue(plan.getOrders().stream().allMatch(o -> o.getStatus() == PlanOrderStatus.DELIVERED));
    }

    @Test
    void aBookingToAWarehouseIsPlannedWithAWarehouseDestination() {
        assertEquals(LocationType.WAREHOUSE, TransportPlanService.destinationTypeOf("WAREHOUSE", "ORDER_TO_WAREHOUSE"));
        assertEquals(LocationType.WAREHOUSE, TransportPlanService.destinationTypeOf(null, "ORDER_TO_WAREHOUSE"));
        assertEquals(LocationType.STORE, TransportPlanService.destinationTypeOf("STORE", "ORDER_TO_STORE"));
        assertEquals(LocationType.STORE, TransportPlanService.destinationTypeOf(null, "ORDER_TO_CUSTOMER"), "the planner's old default is kept for the other types");
        assertEquals(LocationType.STORE, TransportPlanService.destinationTypeOf(null, null));
        assertEquals(LocationType.STORE, TransportPlanService.destinationTypeOf("NOT_A_PLACE", "ORDER_TO_STORE"));
    }
}
