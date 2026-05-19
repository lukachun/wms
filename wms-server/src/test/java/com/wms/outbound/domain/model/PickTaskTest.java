package com.wms.outbound.domain.model;

import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;

class PickTaskTest {
    @Test
    void create_sets_PENDING() {
        PickTask task = PickTask.create(1L, 10L, 100L, 5L, "B001", new BigDecimal("30"));
        assertEquals(PickTaskStatus.PENDING, task.getStatus());
        assertEquals(BigDecimal.ZERO, task.getPickedQty());
    }

    @Test
    void confirm_sets_COMPLETED() {
        PickTask task = PickTask.create(1L, 10L, 100L, 5L, "B001", new BigDecimal("30"));
        task.confirm(new BigDecimal("30"), 2L);
        assertEquals(PickTaskStatus.COMPLETED, task.getStatus());
        assertEquals(new BigDecimal("30"), task.getPickedQty());
        assertNotNull(task.getCompletedAt());
    }

    @Test
    void confirm_already_completed_throws() {
        PickTask task = PickTask.create(1L, 10L, 100L, 5L, "B001", new BigDecimal("30"));
        task.confirm(new BigDecimal("30"), 2L);
        assertThrows(IllegalStateException.class, () -> task.confirm(new BigDecimal("10"), 3L));
    }

    @Test
    void cancel_sets_CANCELLED() {
        PickTask task = PickTask.create(1L, 10L, 100L, 5L, "B001", new BigDecimal("30"));
        task.cancel();
        assertEquals(PickTaskStatus.CANCELLED, task.getStatus());
    }
}
