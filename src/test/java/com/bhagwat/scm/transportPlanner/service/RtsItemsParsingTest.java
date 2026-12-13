package com.bhagwat.scm.transportPlanner.service;

import com.bhagwat.scm.transportPlanner.dto.RtsItemSummary;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** The items of an rts.created event become the plan's orders; a weight that is not given stays unknown, it does not become zero. */
class RtsItemsParsingTest {
    @Test
    void anItemIsReadWithItsWeightAndQuantity() {
        List<RtsItemSummary> items = TransportPlanService.itemsOf(List.of(Map.of("rtsItemId", "i1", "skuId", "SKU-1", "productName", "Honey", "quantity", 3.0, "weightKg", 1.5, "packages", 3)));
        assertEquals(1, items.size());
        assertEquals("i1", items.get(0).getRtsItemId());
        assertEquals(0, new BigDecimal("1.5").compareTo(items.get(0).getWeightKg()));
        assertEquals(0, new BigDecimal("3.0").compareTo(items.get(0).getQuantity()));
        assertEquals(3, items.get(0).getPackages());
    }

    @Test
    void aWeightThatIsNotGivenStaysNull() {
        RtsItemSummary i = TransportPlanService.itemsOf(List.of(Map.of("skuId", "SKU-2", "quantity", 2))).get(0);
        assertNull(i.getWeightKg(), "an item of unknown weight is not given a weight of zero");
        assertNull(i.getVolumeM3());
    }

    @Test
    void whatIsNotAListOfObjectsGivesNoItems() {
        assertTrue(TransportPlanService.itemsOf(null).isEmpty());
        assertTrue(TransportPlanService.itemsOf("x").isEmpty());
        assertTrue(TransportPlanService.itemsOf(List.of("a", 1)).isEmpty());
        assertNull(TransportPlanService.itemsOf(List.of(Map.of("weightKg", "heavy"))).get(0).getWeightKg(), "an unreadable number is unknown, not an error");
    }
}
