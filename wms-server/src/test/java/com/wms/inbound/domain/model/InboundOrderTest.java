package com.wms.inbound.domain.model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class InboundOrderTest {

    private InboundOrder order;

    @BeforeEach
    void setUp() {
        InboundOrderItem item = InboundOrderItem.create(100L, new BigDecimal("100"),
            "B001", LocalDate.now(), LocalDate.now().plusYears(1));
        item.setId(10L);
        order = InboundOrder.create("PURCHASE", 1L, 1L, 1L,
            LocalDate.now().plusDays(3), "test", List.of(item));
        order.setId(1L);
    }

    @Test
    void create_sets_status_NEW_and_generates_orderNo() {
        assertNotNull(order.getOrderNo());
        assertTrue(order.getOrderNo().startsWith("IN"));
        assertEquals(InboundOrderStatus.NEW, order.getStatus());
        assertEquals(1, order.getItems().size());
    }

    @Test
    void receive_partial_updates_status() {
        ReceiveRecord record = order.receive(10L, new BigDecimal("50"), "B001", null, null, 1L);

        assertEquals(InboundOrderStatus.PARTIAL_RECEIVED, order.getStatus());
        assertEquals(new BigDecimal("50"), order.getItems().get(0).getReceivedQty());
        assertNotNull(record);
        assertEquals(new BigDecimal("50"), record.getQty());
    }

    @Test
    void receive_full_updates_status_to_RECEIVED() {
        order.receive(10L, new BigDecimal("100"), "B001", null, null, 1L);
        assertEquals(InboundOrderStatus.RECEIVED, order.getStatus());
        assertEquals("RECEIVED", order.getItems().get(0).getStatus());
    }

    @Test
    void receive_exceeds_remaining_throws() {
        order.receive(10L, new BigDecimal("80"), "B001", null, null, 1L);
        assertThrows(IllegalArgumentException.class,
            () -> order.receive(10L, new BigDecimal("30"), "B001", null, null, 1L));
    }

    @Test
    void receive_cancelled_order_throws() {
        order.cancel();
        assertThrows(IllegalStateException.class,
            () -> order.receive(10L, new BigDecimal("10"), "B001", null, null, 1L));
    }

    @Test
    void cancel_from_NEW_succeeds() {
        order.cancel();
        assertEquals(InboundOrderStatus.CANCELLED, order.getStatus());
    }

    @Test
    void cancel_from_PARTIAL_RECEIVED_throws() {
        order.receive(10L, new BigDecimal("50"), "B001", null, null, 1L);
        assertThrows(IllegalStateException.class, () -> order.cancel());
    }
}
