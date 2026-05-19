package com.wms.inbound.domain.model;

import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;

class PutawayTaskTest {

    @Test
    void create_sets_status_PENDING() {
        PutawayTask task = PutawayTask.create(1L, 10L, 100L, new BigDecimal("50"), "B001", 1L);
        assertEquals(PutawayTaskStatus.PENDING, task.getStatus());
        assertNull(task.getCompletedAt());
    }

    @Test
    void confirm_sets_status_COMPLETED() {
        PutawayTask task = PutawayTask.create(1L, 10L, 100L, new BigDecimal("50"), "B001", 1L);
        task.confirm(20L, 2L);
        assertEquals(PutawayTaskStatus.COMPLETED, task.getStatus());
        assertEquals(20L, task.getToLocationId());
        assertNotNull(task.getCompletedAt());
    }

    @Test
    void confirm_already_completed_throws() {
        PutawayTask task = PutawayTask.create(1L, 10L, 100L, new BigDecimal("50"), "B001", 1L);
        task.confirm(20L, 2L);
        assertThrows(IllegalStateException.class, () -> task.confirm(30L, 3L));
    }
}
