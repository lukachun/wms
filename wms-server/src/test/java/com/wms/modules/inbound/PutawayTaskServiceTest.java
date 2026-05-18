package com.wms.modules.inbound;

import com.wms.shared.exception.BusinessException;
import com.wms.modules.inbound.mapper.InboundOrderItemMapper;
import com.wms.modules.inbound.mapper.InboundOrderMapper;
import com.wms.modules.inbound.mapper.PutawayTaskMapper;
import com.wms.modules.inbound.model.entity.InboundOrder;
import com.wms.modules.inbound.model.entity.InboundOrderItem;
import com.wms.modules.inbound.model.entity.PutawayTask;
import com.wms.modules.inbound.service.PutawayTaskServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PutawayTaskServiceTest {

    @Mock
    private PutawayTaskMapper putawayTaskMapper;

    @Mock
    private InboundOrderItemMapper inboundOrderItemMapper;

    @Mock
    private InboundOrderMapper inboundOrderMapper;

    @InjectMocks
    private PutawayTaskServiceImpl putawayTaskService;

    private PutawayTask task;
    private InboundOrderItem item;
    private InboundOrder order;

    @BeforeEach
    void setUp() {
        task = new PutawayTask();
        task.setId(1L);
        task.setOrderId(1L);
        task.setOrderItemId(10L);
        task.setSkuId(100L);
        task.setQty(new BigDecimal("50"));
        task.setStatus("PENDING");

        item = new InboundOrderItem();
        item.setId(10L);
        item.setOrderId(1L);
        item.setSkuId(100L);
        item.setExpectedQty(new BigDecimal("100"));
        item.setReceivedQty(new BigDecimal("100"));
        item.setPutawayQty(BigDecimal.ZERO);
        item.setStatus("RECEIVED");

        order = new InboundOrder();
        order.setId(1L);
        order.setStatus("RECEIVED");
    }

    @Test
    void confirmPutaway_success_partial() {
        when(putawayTaskMapper.selectById(1L)).thenReturn(task);
        when(putawayTaskMapper.updateById(any())).thenReturn(1);
        when(inboundOrderItemMapper.selectById(10L)).thenReturn(item);
        when(inboundOrderItemMapper.updateById(any())).thenReturn(1);

        InboundOrderItem notFullyPutaway = new InboundOrderItem();
        notFullyPutaway.setExpectedQty(new BigDecimal("100"));
        notFullyPutaway.setReceivedQty(new BigDecimal("100"));
        notFullyPutaway.setPutawayQty(new BigDecimal("50"));
        when(inboundOrderItemMapper.selectList(any())).thenReturn(List.of(notFullyPutaway));

        putawayTaskService.confirmPutaway(1L, 20L, 1L);

        assertEquals("COMPLETED", task.getStatus());
        assertEquals(20L, task.getToLocationId());
        assertNotNull(task.getCompletedAt());
        assertEquals(new BigDecimal("50"), item.getPutawayQty());
        verify(inboundOrderMapper, never()).updateById(any());
    }

    @Test
    void confirmPutaway_success_all_putaway_completes_order() {
        when(putawayTaskMapper.selectById(1L)).thenReturn(task);
        when(putawayTaskMapper.updateById(any())).thenReturn(1);
        when(inboundOrderItemMapper.selectById(10L)).thenReturn(item);
        when(inboundOrderItemMapper.updateById(any())).thenReturn(1);

        InboundOrderItem fullyPutaway = new InboundOrderItem();
        fullyPutaway.setExpectedQty(new BigDecimal("100"));
        fullyPutaway.setReceivedQty(new BigDecimal("100"));
        fullyPutaway.setPutawayQty(new BigDecimal("100"));
        when(inboundOrderItemMapper.selectList(any())).thenReturn(List.of(fullyPutaway));
        when(inboundOrderMapper.selectById(1L)).thenReturn(order);
        when(inboundOrderMapper.updateById(any())).thenReturn(1);

        putawayTaskService.confirmPutaway(1L, 20L, 1L);

        assertEquals("COMPLETED", order.getStatus());
        verify(inboundOrderMapper).updateById(order);
    }

    @Test
    void confirmPutaway_updates_item_status_to_putaway() {
        item.setExpectedQty(new BigDecimal("50"));
        item.setReceivedQty(new BigDecimal("50"));
        item.setPutawayQty(BigDecimal.ZERO);
        task.setQty(new BigDecimal("50"));

        when(putawayTaskMapper.selectById(1L)).thenReturn(task);
        when(putawayTaskMapper.updateById(any())).thenReturn(1);
        when(inboundOrderItemMapper.selectById(10L)).thenReturn(item);
        when(inboundOrderItemMapper.updateById(any())).thenReturn(1);
        // After putaway, item has putawayQty=50, receivedQty=50, expectedQty=50 → allPutaway=true
        when(inboundOrderItemMapper.selectList(any())).thenReturn(List.of(item));
        when(inboundOrderMapper.selectById(1L)).thenReturn(order);
        when(inboundOrderMapper.updateById(any())).thenReturn(1);

        putawayTaskService.confirmPutaway(1L, 20L, 1L);

        assertEquals("PUTAWAY", item.getStatus());
    }

    @Test
    void confirmPutaway_nonexistent_task_throws_404() {
        when(putawayTaskMapper.selectById(999L)).thenReturn(null);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> putawayTaskService.confirmPutaway(999L, 20L, 1L));
        assertEquals(404, ex.getCode());
    }

    @Test
    void confirmPutaway_already_completed_throws_400() {
        task.setStatus("COMPLETED");
        when(putawayTaskMapper.selectById(1L)).thenReturn(task);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> putawayTaskService.confirmPutaway(1L, 20L, 1L));
        assertEquals(400, ex.getCode());
    }

    @Test
    void confirmPutaway_fallback_to_sku_lookup_when_no_itemId() {
        task.setOrderItemId(null);
        when(putawayTaskMapper.selectById(1L)).thenReturn(task);
        when(putawayTaskMapper.updateById(any())).thenReturn(1);
        when(inboundOrderItemMapper.selectOne(any())).thenReturn(item);
        when(inboundOrderItemMapper.updateById(any())).thenReturn(1);
        when(inboundOrderItemMapper.selectList(any())).thenReturn(List.of(item));

        putawayTaskService.confirmPutaway(1L, 20L, 1L);

        verify(inboundOrderItemMapper).selectOne(any());
        assertEquals(new BigDecimal("50"), item.getPutawayQty());
    }

    @Test
    void createTask_delegates_to_mapper() {
        when(putawayTaskMapper.insert(any())).thenReturn(1);

        putawayTaskService.createTask(task);

        verify(putawayTaskMapper).insert(task);
    }
}
