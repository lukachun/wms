package com.wms.outbound.domain.model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class OutboundOrderTest {
    private OutboundOrder order;

    @BeforeEach
    void setUp() {
        OutboundOrderItem item = OutboundOrderItem.create(100L, new BigDecimal("50"), null);
        order = OutboundOrder.create("SALES", 1L, 1L, 1L, "test", List.of(item));
        order.setId(1L);
    }

    @Test
    void create_sets_NEW_status() {
        assertTrue(order.getOrderNo().startsWith("OUT"));
        assertEquals(OutboundOrderStatus.NEW, order.getStatus());
    }

    @Test
    void assertCanAllocate_from_NEW_succeeds() {
        assertDoesNotThrow(() -> order.assertCanAllocate());
    }

    @Test
    void assertCanAllocate_from_ALLOCATED_throws() {
        order.markAllocated();
        assertThrows(IllegalStateException.class, () -> order.assertCanAllocate());
    }

    @Test
    void ship_from_PICKED_succeeds() {
        order.markAllocated();
        order.markPicked();
        order.ship();
        assertEquals(OutboundOrderStatus.SHIPPED, order.getStatus());
    }

    @Test
    void ship_from_NEW_throws() {
        assertThrows(IllegalStateException.class, () -> order.ship());
    }

    @Test
    void cancel_from_NEW_succeeds() {
        order.cancel();
        assertEquals(OutboundOrderStatus.CANCELLED, order.getStatus());
    }

    @Test
    void cancel_from_ALLOCATED_succeeds() {
        order.markAllocated();
        order.cancel();
        assertEquals(OutboundOrderStatus.CANCELLED, order.getStatus());
    }

    @Test
    void cancel_from_PICKED_throws() {
        order.markAllocated();
        order.markPicked();
        assertThrows(IllegalStateException.class, () -> order.cancel());
    }
}
