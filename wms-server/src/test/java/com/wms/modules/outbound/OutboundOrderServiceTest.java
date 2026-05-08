package com.wms.modules.outbound;

import com.wms.common.exception.BusinessException;
import com.wms.modules.inventory.mapper.InventoryMapper;
import com.wms.modules.inventory.model.entity.Inventory;
import com.wms.modules.inventory.service.InventoryService;
import com.wms.modules.outbound.mapper.OutboundOrderItemMapper;
import com.wms.modules.outbound.mapper.OutboundOrderMapper;
import com.wms.modules.outbound.mapper.PickTaskMapper;
import com.wms.modules.outbound.model.entity.OutboundOrder;
import com.wms.modules.outbound.model.entity.OutboundOrderItem;
import com.wms.modules.outbound.model.entity.PickTask;
import com.wms.modules.outbound.service.OutboundOrderServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OutboundOrderServiceTest {

    @Mock
    private OutboundOrderMapper outboundOrderMapper;

    @Mock
    private OutboundOrderItemMapper outboundOrderItemMapper;

    @Mock
    private PickTaskMapper pickTaskMapper;

    @Mock
    private InventoryMapper inventoryMapper;

    @Mock
    private InventoryService inventoryService;

    @InjectMocks
    private OutboundOrderServiceImpl outboundOrderService;

    private OutboundOrder order;
    private OutboundOrderItem item;
    private Inventory inventory;

    @BeforeEach
    void setUp() {
        order = new OutboundOrder();
        order.setId(1L);
        order.setOrderNo("OUT202605011234");
        order.setWarehouseId(1L);
        order.setStatus("NEW");

        item = new OutboundOrderItem();
        item.setId(10L);
        item.setOrderId(1L);
        item.setSkuId(100L);
        item.setRequiredQty(new BigDecimal("50"));
        item.setAllocatedQty(BigDecimal.ZERO);
        item.setPickedQty(BigDecimal.ZERO);
        item.setStatus("NEW");

        inventory = new Inventory();
        inventory.setId(1L);
        inventory.setWarehouseId(1L);
        inventory.setSkuId(100L);
        inventory.setLocationId(10L);
        inventory.setBatchNo("B001");
        inventory.setQtyAvailable(new BigDecimal("200"));
    }

    // ======== createOrder tests ========

    @Test
    void createOrder_generates_order_no_and_inserts() {
        OutboundOrder newOrder = new OutboundOrder();
        newOrder.setBizType("SALES");
        newOrder.setWarehouseId(1L);

        OutboundOrderItem newItem = new OutboundOrderItem();
        newItem.setSkuId(100L);
        newItem.setRequiredQty(new BigDecimal("50"));

        when(outboundOrderMapper.insert(any())).thenAnswer(invocation -> {
            OutboundOrder o = invocation.getArgument(0);
            o.setId(1L);
            return 1;
        });
        when(outboundOrderItemMapper.insert(any())).thenReturn(1);

        outboundOrderService.createOrder(newOrder, List.of(newItem));

        assertTrue(newOrder.getOrderNo().startsWith("OUT"));
        assertEquals("NEW", newOrder.getStatus());
        verify(outboundOrderMapper).insert(newOrder);
        verify(outboundOrderItemMapper).insert(any());
    }

    @Test
    void createOrder_sets_item_defaults() {
        OutboundOrder newOrder = new OutboundOrder();
        OutboundOrderItem newItem = new OutboundOrderItem();
        newItem.setSkuId(100L);
        newItem.setRequiredQty(new BigDecimal("50"));

        when(outboundOrderMapper.insert(any())).thenAnswer(invocation -> {
            OutboundOrder o = invocation.getArgument(0);
            o.setId(1L);
            return 1;
        });
        when(outboundOrderItemMapper.insert(any())).thenReturn(1);

        outboundOrderService.createOrder(newOrder, List.of(newItem));

        ArgumentCaptor<OutboundOrderItem> captor = ArgumentCaptor.forClass(OutboundOrderItem.class);
        verify(outboundOrderItemMapper).insert(captor.capture());
        OutboundOrderItem inserted = captor.getValue();
        assertEquals(BigDecimal.ZERO, inserted.getAllocatedQty());
        assertEquals(BigDecimal.ZERO, inserted.getPickedQty());
        assertEquals("NEW", inserted.getStatus());
    }

    // ======== allocateInventory tests ========

    @Test
    void allocateInventory_success_fifo() {
        when(outboundOrderMapper.selectById(1L)).thenReturn(order);
        when(outboundOrderItemMapper.selectList(any())).thenReturn(List.of(item));
        when(inventoryMapper.selectList(any())).thenReturn(List.of(inventory));
        when(pickTaskMapper.insert(any())).thenReturn(1);
        when(outboundOrderItemMapper.updateById(any())).thenReturn(1);
        when(outboundOrderMapper.updateById(any())).thenReturn(1);

        outboundOrderService.allocateInventory(1L);

        verify(inventoryService).lockStock(eq(1L), eq(new BigDecimal("50")), eq("OUTBOUND"), any());
        assertEquals(new BigDecimal("50"), item.getAllocatedQty());
        assertEquals("ALLOCATED", item.getStatus());
        assertEquals("ALLOCATED", order.getStatus());
    }

    @Test
    void allocateInventory_multiple_inventory_lots_fifo() {
        Inventory inv1 = new Inventory();
        inv1.setId(1L);
        inv1.setLocationId(10L);
        inv1.setBatchNo("B001");
        inv1.setQtyAvailable(new BigDecimal("30"));

        Inventory inv2 = new Inventory();
        inv2.setId(2L);
        inv2.setLocationId(11L);
        inv2.setBatchNo("B002");
        inv2.setQtyAvailable(new BigDecimal("40"));

        when(outboundOrderMapper.selectById(1L)).thenReturn(order);
        when(outboundOrderItemMapper.selectList(any())).thenReturn(List.of(item));
        when(inventoryMapper.selectList(any())).thenReturn(List.of(inv1, inv2));
        when(pickTaskMapper.insert(any())).thenReturn(1);
        when(outboundOrderItemMapper.updateById(any())).thenReturn(1);
        when(outboundOrderMapper.updateById(any())).thenReturn(1);

        outboundOrderService.allocateInventory(1L);

        // Should lock 30 from inv1 and 20 from inv2 (FIFO)
        verify(inventoryService).lockStock(eq(1L), eq(new BigDecimal("30")), eq("OUTBOUND"), any());
        verify(inventoryService).lockStock(eq(2L), eq(new BigDecimal("20")), eq("OUTBOUND"), any());
        assertEquals(new BigDecimal("50"), item.getAllocatedQty());
    }

    @Test
    void allocateInventory_nonexistent_order_throws_404() {
        when(outboundOrderMapper.selectById(999L)).thenReturn(null);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> outboundOrderService.allocateInventory(999L));
        assertEquals(404, ex.getCode());
    }

    @Test
    void allocateInventory_wrong_status_throws_400() {
        order.setStatus("ALLOCATED");
        when(outboundOrderMapper.selectById(1L)).thenReturn(order);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> outboundOrderService.allocateInventory(1L));
        assertEquals(400, ex.getCode());
    }

    // ======== confirmPick tests ========

    @Test
    void confirmPick_success_order_becomes_picked() {
        PickTask task = new PickTask();
        task.setId(1L);
        task.setOrderId(1L);
        task.setOrderItemId(10L);
        task.setSkuId(100L);
        task.setRequiredQty(new BigDecimal("50"));
        task.setPickedQty(BigDecimal.ZERO);
        task.setStatus("PENDING");

        when(pickTaskMapper.selectById(1L)).thenReturn(task);
        when(pickTaskMapper.updateById(any())).thenReturn(1);
        when(outboundOrderItemMapper.selectById(10L)).thenReturn(item);
        when(outboundOrderItemMapper.updateById(any())).thenReturn(1);
        when(pickTaskMapper.selectCount(any())).thenReturn(0L); // all tasks completed
        when(outboundOrderMapper.selectById(1L)).thenReturn(order);
        when(outboundOrderMapper.updateById(any())).thenReturn(1);

        outboundOrderService.confirmPick(1L, new BigDecimal("50"), 1L);

        assertEquals("COMPLETED", task.getStatus());
        assertEquals(new BigDecimal("50"), task.getPickedQty());
        assertEquals("PICKED", order.getStatus());
    }

    @Test
    void confirmPick_not_all_tasks_done_order_stays() {
        PickTask task = new PickTask();
        task.setId(1L);
        task.setOrderId(1L);
        task.setOrderItemId(10L);
        task.setStatus("PENDING");
        task.setPickedQty(BigDecimal.ZERO);

        when(pickTaskMapper.selectById(1L)).thenReturn(task);
        when(pickTaskMapper.updateById(any())).thenReturn(1);
        when(outboundOrderItemMapper.selectById(10L)).thenReturn(item);
        when(outboundOrderItemMapper.updateById(any())).thenReturn(1);
        when(pickTaskMapper.selectCount(any())).thenReturn(2L); // some tasks still pending

        outboundOrderService.confirmPick(1L, new BigDecimal("50"), 1L);

        verify(outboundOrderMapper, never()).updateById(any());
    }

    @Test
    void confirmPick_nonexistent_task_throws_404() {
        when(pickTaskMapper.selectById(999L)).thenReturn(null);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> outboundOrderService.confirmPick(999L, BigDecimal.TEN, 1L));
        assertEquals(404, ex.getCode());
    }

    @Test
    void confirmPick_already_completed_throws_400() {
        PickTask task = new PickTask();
        task.setId(1L);
        task.setStatus("COMPLETED");

        when(pickTaskMapper.selectById(1L)).thenReturn(task);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> outboundOrderService.confirmPick(1L, BigDecimal.TEN, 1L));
        assertEquals(400, ex.getCode());
    }

    // ======== shipOrder tests ========

    @Test
    void shipOrder_success() {
        order.setStatus("PICKED");
        PickTask task = new PickTask();
        task.setSkuId(100L);
        task.setLocationId(10L);
        task.setBatchNo("B001");
        task.setPickedQty(new BigDecimal("50"));

        when(outboundOrderMapper.selectById(1L)).thenReturn(order);
        when(pickTaskMapper.selectList(any())).thenReturn(List.of(task));
        when(inventoryMapper.selectOne(any())).thenReturn(inventory);
        when(outboundOrderMapper.updateById(any())).thenReturn(1);

        outboundOrderService.shipOrder(1L);

        verify(inventoryService).deductLockedStock(eq(1L), eq(new BigDecimal("50")), eq("OUTBOUND"), any());
        assertEquals("SHIPPED", order.getStatus());
    }

    @Test
    void shipOrder_wrong_status_throws_400() {
        order.setStatus("ALLOCATED");
        when(outboundOrderMapper.selectById(1L)).thenReturn(order);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> outboundOrderService.shipOrder(1L));
        assertEquals(400, ex.getCode());
    }

    @Test
    void shipOrder_nonexistent_throws_404() {
        when(outboundOrderMapper.selectById(999L)).thenReturn(null);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> outboundOrderService.shipOrder(999L));
        assertEquals(404, ex.getCode());
    }

    // ======== cancelOrder tests ========

    @Test
    void cancelOrder_new_status_success() {
        when(outboundOrderMapper.selectById(1L)).thenReturn(order);
        when(outboundOrderMapper.updateById(any())).thenReturn(1);

        outboundOrderService.cancelOrder(1L);

        assertEquals("CANCELLED", order.getStatus());
    }

    @Test
    void cancelOrder_allocated_releases_locks() {
        order.setStatus("ALLOCATED");
        PickTask task = new PickTask();
        task.setSkuId(100L);
        task.setLocationId(10L);
        task.setBatchNo("B001");
        task.setRequiredQty(new BigDecimal("50"));
        task.setStatus("PENDING");

        when(outboundOrderMapper.selectById(1L)).thenReturn(order);
        when(pickTaskMapper.selectList(any())).thenReturn(List.of(task));
        when(inventoryMapper.selectOne(any())).thenReturn(inventory);
        when(pickTaskMapper.updateById(any())).thenReturn(1);
        when(outboundOrderMapper.updateById(any())).thenReturn(1);

        outboundOrderService.cancelOrder(1L);

        verify(inventoryService).releaseLock(eq(1L), eq(new BigDecimal("50")), eq("OUTBOUND"), any());
        assertEquals("CANCELLED", task.getStatus());
        assertEquals("CANCELLED", order.getStatus());
    }

    @Test
    void cancelOrder_picked_status_throws_400() {
        order.setStatus("PICKED");
        when(outboundOrderMapper.selectById(1L)).thenReturn(order);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> outboundOrderService.cancelOrder(1L));
        assertEquals(400, ex.getCode());
    }

    // ======== getOrderDetail tests ========

    @Test
    void getOrderDetail_success() {
        when(outboundOrderMapper.selectById(1L)).thenReturn(order);
        when(outboundOrderItemMapper.selectList(any())).thenReturn(List.of(item));

        var detail = outboundOrderService.getOrderDetail(1L);

        assertEquals(order, detail.get("order"));
        assertEquals(List.of(item), detail.get("items"));
    }

    @Test
    void getOrderDetail_nonexistent_throws_404() {
        when(outboundOrderMapper.selectById(999L)).thenReturn(null);

        assertThrows(BusinessException.class,
                () -> outboundOrderService.getOrderDetail(999L));
    }
}
