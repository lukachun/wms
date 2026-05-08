package com.wms.modules.inbound;

import com.wms.common.exception.BusinessException;
import com.wms.modules.inbound.mapper.InboundOrderItemMapper;
import com.wms.modules.inbound.mapper.InboundOrderMapper;
import com.wms.modules.inbound.mapper.PutawayTaskMapper;
import com.wms.modules.inbound.mapper.ReceiveRecordMapper;
import com.wms.modules.inbound.model.entity.InboundOrder;
import com.wms.modules.inbound.model.entity.InboundOrderItem;
import com.wms.modules.inbound.service.InboundOrderServiceImpl;
import com.wms.modules.inventory.service.InventoryService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InboundOrderServiceTest {

    @Mock
    private InboundOrderMapper inboundOrderMapper;

    @Mock
    private InboundOrderItemMapper inboundOrderItemMapper;

    @Mock
    private ReceiveRecordMapper receiveRecordMapper;

    @Mock
    private PutawayTaskMapper putawayTaskMapper;

    @Mock
    private InventoryService inventoryService;

    @InjectMocks
    private InboundOrderServiceImpl inboundOrderService;

    private InboundOrder order;
    private InboundOrderItem item;

    @BeforeEach
    void setUp() {
        order = new InboundOrder();
        order.setId(1L);
        order.setOrderNo("IN202605011234");
        order.setWarehouseId(1L);
        order.setOwnerId(1L);
        order.setStatus("NEW");

        item = new InboundOrderItem();
        item.setId(10L);
        item.setOrderId(1L);
        item.setSkuId(100L);
        item.setExpectedQty(new BigDecimal("100"));
        item.setReceivedQty(BigDecimal.ZERO);
        item.setPutawayQty(BigDecimal.ZERO);
        item.setStatus("PENDING");
    }

    // ======== createOrder tests ========

    @Test
    void createOrder_generates_order_no_and_inserts() {
        InboundOrder newOrder = new InboundOrder();
        newOrder.setBizType("PURCHASE");
        newOrder.setWarehouseId(1L);

        InboundOrderItem newItem = new InboundOrderItem();
        newItem.setSkuId(100L);
        newItem.setExpectedQty(new BigDecimal("50"));

        when(inboundOrderMapper.insert(any())).thenAnswer(invocation -> {
            InboundOrder o = invocation.getArgument(0);
            o.setId(1L);
            return 1;
        });
        when(inboundOrderItemMapper.insert(any())).thenReturn(1);

        inboundOrderService.createOrder(newOrder, List.of(newItem));

        assertNotNull(newOrder.getOrderNo());
        assertTrue(newOrder.getOrderNo().startsWith("IN"));
        assertEquals("NEW", newOrder.getStatus());
        verify(inboundOrderMapper).insert(newOrder);
        verify(inboundOrderItemMapper).insert(any());
    }

    @Test
    void createOrder_sets_item_defaults() {
        InboundOrder newOrder = new InboundOrder();
        InboundOrderItem newItem = new InboundOrderItem();
        newItem.setSkuId(100L);
        newItem.setExpectedQty(new BigDecimal("50"));

        when(inboundOrderMapper.insert(any())).thenAnswer(invocation -> {
            InboundOrder o = invocation.getArgument(0);
            o.setId(1L);
            return 1;
        });
        when(inboundOrderItemMapper.insert(any())).thenReturn(1);

        inboundOrderService.createOrder(newOrder, List.of(newItem));

        ArgumentCaptor<InboundOrderItem> captor = ArgumentCaptor.forClass(InboundOrderItem.class);
        verify(inboundOrderItemMapper).insert(captor.capture());
        InboundOrderItem inserted = captor.getValue();
        assertEquals(BigDecimal.ZERO, inserted.getReceivedQty());
        assertEquals(BigDecimal.ZERO, inserted.getPutawayQty());
        assertEquals("PENDING", inserted.getStatus());
        assertEquals(1L, inserted.getOrderId());
    }

    // ======== receive tests ========

    @Test
    void receive_success_partial() {
        when(inboundOrderMapper.selectById(1L)).thenReturn(order);
        when(inboundOrderItemMapper.selectById(10L)).thenReturn(item);
        when(receiveRecordMapper.insert(any())).thenReturn(1);
        when(putawayTaskMapper.insert(any())).thenReturn(1);
        when(inboundOrderItemMapper.updateById(any())).thenReturn(1);
        when(inboundOrderItemMapper.selectList(any())).thenReturn(List.of(item));
        when(inboundOrderMapper.updateById(any())).thenReturn(1);

        inboundOrderService.receive(1L, 10L, new BigDecimal("50"), "B001",
                LocalDate.now(), LocalDate.now().plusYears(1), 1L);

        assertEquals(new BigDecimal("50"), item.getReceivedQty());
        assertEquals("PARTIAL_RECEIVED", item.getStatus());
        verify(inventoryService).addStock(eq(1L), eq(1L), eq(100L), eq(1L),
                eq("B001"), eq(new BigDecimal("50")), eq("INBOUND"), any(), eq(1L));
    }

    @Test
    void receive_success_fully_received() {
        when(inboundOrderMapper.selectById(1L)).thenReturn(order);
        when(inboundOrderItemMapper.selectById(10L)).thenReturn(item);
        when(receiveRecordMapper.insert(any())).thenReturn(1);
        when(putawayTaskMapper.insert(any())).thenReturn(1);
        when(inboundOrderItemMapper.updateById(any())).thenReturn(1);

        // After receiving 100, allReceived check
        InboundOrderItem fullyReceived = new InboundOrderItem();
        fullyReceived.setExpectedQty(new BigDecimal("100"));
        fullyReceived.setReceivedQty(new BigDecimal("100"));
        when(inboundOrderItemMapper.selectList(any())).thenReturn(List.of(fullyReceived));
        when(inboundOrderMapper.updateById(any())).thenReturn(1);

        inboundOrderService.receive(1L, 10L, new BigDecimal("100"), "B001",
                LocalDate.now(), LocalDate.now().plusYears(1), 1L);

        assertEquals(new BigDecimal("100"), item.getReceivedQty());
        assertEquals("RECEIVED", item.getStatus());
    }

    @Test
    void receive_exceeds_remaining_qty_throws_400() {
        item.setReceivedQty(new BigDecimal("80")); // remaining = 20
        when(inboundOrderMapper.selectById(1L)).thenReturn(order);
        when(inboundOrderItemMapper.selectById(10L)).thenReturn(item);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> inboundOrderService.receive(1L, 10L, new BigDecimal("30"), "B001",
                        LocalDate.now(), null, 1L));
        assertEquals(400, ex.getCode());
        assertTrue(ex.getMessage().contains("Remaining"));
    }

    @Test
    void receive_cancelled_order_throws_400() {
        order.setStatus("CANCELLED");
        when(inboundOrderMapper.selectById(1L)).thenReturn(order);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> inboundOrderService.receive(1L, 10L, new BigDecimal("10"), "B001",
                        null, null, 1L));
        assertEquals(400, ex.getCode());
    }

    @Test
    void receive_nonexistent_order_throws_404() {
        when(inboundOrderMapper.selectById(999L)).thenReturn(null);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> inboundOrderService.receive(999L, 10L, BigDecimal.TEN, "B001",
                        null, null, 1L));
        assertEquals(404, ex.getCode());
    }

    @Test
    void receive_item_not_belonging_to_order_throws_404() {
        item.setOrderId(2L); // different order
        when(inboundOrderMapper.selectById(1L)).thenReturn(order);
        when(inboundOrderItemMapper.selectById(10L)).thenReturn(item);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> inboundOrderService.receive(1L, 10L, BigDecimal.TEN, "B001",
                        null, null, 1L));
        assertEquals(404, ex.getCode());
    }

    // ======== cancelOrder tests ========

    @Test
    void cancelOrder_success() {
        when(inboundOrderMapper.selectById(1L)).thenReturn(order);
        when(inboundOrderMapper.updateById(any())).thenReturn(1);

        inboundOrderService.cancelOrder(1L);

        assertEquals("CANCELLED", order.getStatus());
        verify(inboundOrderMapper).updateById(order);
    }

    @Test
    void cancelOrder_non_new_status_throws_400() {
        order.setStatus("PARTIAL_RECEIVED");
        when(inboundOrderMapper.selectById(1L)).thenReturn(order);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> inboundOrderService.cancelOrder(1L));
        assertEquals(400, ex.getCode());
    }

    @Test
    void cancelOrder_nonexistent_throws_404() {
        when(inboundOrderMapper.selectById(999L)).thenReturn(null);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> inboundOrderService.cancelOrder(999L));
        assertEquals(404, ex.getCode());
    }

    // ======== getOrderDetail tests ========

    @Test
    void getOrderDetail_success() {
        when(inboundOrderMapper.selectById(1L)).thenReturn(order);
        when(inboundOrderItemMapper.selectList(any())).thenReturn(List.of(item));

        var detail = inboundOrderService.getOrderDetail(1L);

        assertNotNull(detail);
        assertEquals(order, detail.getOrder());
        assertEquals(1, detail.getItems().size());
    }

    @Test
    void getOrderDetail_nonexistent_throws_404() {
        when(inboundOrderMapper.selectById(999L)).thenReturn(null);

        assertThrows(BusinessException.class,
                () -> inboundOrderService.getOrderDetail(999L));
    }
}
