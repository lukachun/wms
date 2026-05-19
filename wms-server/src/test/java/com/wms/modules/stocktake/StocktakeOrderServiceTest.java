package com.wms.modules.stocktake;

import com.wms.shared.exception.BusinessException;
import com.wms.inventory.application.InventoryApplicationService;
import com.wms.inventory.application.dto.AdjustStockCommand;
import com.wms.inventory.application.dto.InventoryView;
import com.wms.modules.stocktake.mapper.StocktakeOrderItemMapper;
import com.wms.modules.stocktake.mapper.StocktakeOrderMapper;
import com.wms.modules.stocktake.model.dto.CountItemDTO;
import com.wms.modules.stocktake.model.entity.StocktakeOrder;
import com.wms.modules.stocktake.model.entity.StocktakeOrderItem;
import com.wms.modules.stocktake.service.StocktakeOrderServiceImpl;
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
class StocktakeOrderServiceTest {

    @Mock
    private StocktakeOrderMapper stocktakeOrderMapper;

    @Mock
    private StocktakeOrderItemMapper stocktakeOrderItemMapper;

    @Mock
    private InventoryApplicationService inventoryAppService;

    @InjectMocks
    private StocktakeOrderServiceImpl stocktakeOrderService;

    private StocktakeOrder order;
    private StocktakeOrderItem item;
    private InventoryView inventoryView;

    @BeforeEach
    void setUp() {
        order = new StocktakeOrder();
        order.setId(1L);
        order.setOrderNo("ST202605011234");
        order.setWarehouseId(1L);
        order.setStatus("CREATED");

        item = new StocktakeOrderItem();
        item.setId(10L);
        item.setOrderId(1L);
        item.setLocationId(10L);
        item.setSkuId(100L);
        item.setBatchNo("B001");
        item.setSystemQty(new BigDecimal("100"));
        item.setStatus("CREATED");

        inventoryView = new InventoryView(1L, 1L, 1L, 100L, 10L, "B001", "QUALIFIED",
                new BigDecimal("100"), new BigDecimal("100"), BigDecimal.ZERO, BigDecimal.ZERO);
    }

    // ======== createOrder tests ========

    @Test
    void createOrder_generates_order_no_and_snapshots_inventory() {
        StocktakeOrder newOrder = new StocktakeOrder();
        newOrder.setWarehouseId(1L);
        newOrder.setStocktakeType("PARTIAL");

        when(stocktakeOrderMapper.insert(any())).thenAnswer(invocation -> {
            StocktakeOrder o = invocation.getArgument(0);
            o.setId(1L);
            return 1;
        });
        when(inventoryAppService.findByWarehouseAndLocation(1L, 10L)).thenReturn(List.of(inventoryView));
        when(stocktakeOrderItemMapper.insert(any())).thenReturn(1);

        StocktakeOrder result = stocktakeOrderService.createOrder(newOrder, List.of(10L));

        assertTrue(result.getOrderNo().startsWith("ST"));
        assertEquals("CREATED", result.getStatus());
        verify(stocktakeOrderMapper).insert(any());

        ArgumentCaptor<StocktakeOrderItem> captor = ArgumentCaptor.forClass(StocktakeOrderItem.class);
        verify(stocktakeOrderItemMapper).insert(captor.capture());
        StocktakeOrderItem insertedItem = captor.getValue();
        assertEquals(new BigDecimal("100"), insertedItem.getSystemQty());
        assertEquals(100L, insertedItem.getSkuId());
        assertEquals(10L, insertedItem.getLocationId());
    }

    @Test
    void createOrder_no_inventory_at_location_creates_no_items() {
        StocktakeOrder newOrder = new StocktakeOrder();
        newOrder.setWarehouseId(1L);

        when(stocktakeOrderMapper.insert(any())).thenAnswer(invocation -> {
            StocktakeOrder o = invocation.getArgument(0);
            o.setId(1L);
            return 1;
        });
        when(inventoryAppService.findByWarehouseAndLocation(1L, 10L)).thenReturn(List.of());

        stocktakeOrderService.createOrder(newOrder, List.of(10L));

        verify(stocktakeOrderItemMapper, never()).insert(any());
    }

    // ======== countItems tests ========

    @Test
    void countItems_success_all_counted_transitions_to_pending_review() {
        CountItemDTO count = new CountItemDTO();
        count.setItemId(10L);
        count.setActualQty(new BigDecimal("95"));

        when(stocktakeOrderMapper.selectById(1L)).thenReturn(order);
        when(stocktakeOrderItemMapper.selectById(10L)).thenReturn(item);
        when(stocktakeOrderItemMapper.updateById(any())).thenReturn(1);
        when(stocktakeOrderItemMapper.selectCount(any())).thenReturn(0L); // all counted
        when(stocktakeOrderMapper.updateById(any())).thenReturn(1);

        stocktakeOrderService.countItems(1L, List.of(count));

        assertEquals(new BigDecimal("95"), item.getActualQty());
        assertEquals(new BigDecimal("-5"), item.getDiffQty());
        assertEquals("COUNTED", item.getStatus());
        assertEquals("PENDING_REVIEW", order.getStatus());
    }

    @Test
    void countItems_partial_count_does_not_transition() {
        CountItemDTO count = new CountItemDTO();
        count.setItemId(10L);
        count.setActualQty(new BigDecimal("95"));

        when(stocktakeOrderMapper.selectById(1L)).thenReturn(order);
        when(stocktakeOrderItemMapper.selectById(10L)).thenReturn(item);
        when(stocktakeOrderItemMapper.updateById(any())).thenReturn(1);
        when(stocktakeOrderItemMapper.selectCount(any())).thenReturn(2L); // uncounted items remain

        stocktakeOrderService.countItems(1L, List.of(count));

        assertEquals("CREATED", order.getStatus()); // not updated
        verify(stocktakeOrderMapper, never()).updateById(any());
    }

    @Test
    void countItems_nonexistent_order_throws_404() {
        when(stocktakeOrderMapper.selectById(999L)).thenReturn(null);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> stocktakeOrderService.countItems(999L, List.of()));
        assertEquals(404, ex.getCode());
    }

    @Test
    void countItems_invalid_item_throws_400() {
        CountItemDTO count = new CountItemDTO();
        count.setItemId(99L);
        count.setActualQty(BigDecimal.TEN);

        when(stocktakeOrderMapper.selectById(1L)).thenReturn(order);
        when(stocktakeOrderItemMapper.selectById(99L)).thenReturn(null);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> stocktakeOrderService.countItems(1L, List.of(count)));
        assertEquals(400, ex.getCode());
    }

    @Test
    void countItems_item_from_different_order_throws_400() {
        item.setOrderId(2L); // belongs to different order
        CountItemDTO count = new CountItemDTO();
        count.setItemId(10L);
        count.setActualQty(BigDecimal.TEN);

        when(stocktakeOrderMapper.selectById(1L)).thenReturn(order);
        when(stocktakeOrderItemMapper.selectById(10L)).thenReturn(item);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> stocktakeOrderService.countItems(1L, List.of(count)));
        assertEquals(400, ex.getCode());
    }

    // ======== reviewOrder tests ========

    @Test
    void reviewOrder_success() {
        order.setStatus("PENDING_REVIEW");
        when(stocktakeOrderMapper.selectById(1L)).thenReturn(order);
        when(stocktakeOrderMapper.updateById(any())).thenReturn(1);

        stocktakeOrderService.reviewOrder(1L, 1L);

        assertEquals("REVIEWED", order.getStatus());
    }

    @Test
    void reviewOrder_wrong_status_throws_400() {
        order.setStatus("CREATED");
        when(stocktakeOrderMapper.selectById(1L)).thenReturn(order);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> stocktakeOrderService.reviewOrder(1L, 1L));
        assertEquals(400, ex.getCode());
    }

    @Test
    void reviewOrder_nonexistent_throws_404() {
        when(stocktakeOrderMapper.selectById(999L)).thenReturn(null);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> stocktakeOrderService.reviewOrder(999L, 1L));
        assertEquals(404, ex.getCode());
    }

    // ======== adjustInventory tests ========

    @Test
    void adjustInventory_success_with_diff() {
        order.setStatus("REVIEWED");
        item.setDiffQty(new BigDecimal("-5"));

        when(stocktakeOrderMapper.selectById(1L)).thenReturn(order);
        when(stocktakeOrderItemMapper.selectList(any())).thenReturn(List.of(item));
        when(inventoryAppService.findByWarehouseSkuLocationBatch(1L, 100L, 10L, "B001")).thenReturn(inventoryView);
        when(stocktakeOrderMapper.updateById(any())).thenReturn(1);

        stocktakeOrderService.adjustInventory(1L, 1L);

        ArgumentCaptor<AdjustStockCommand> captor = ArgumentCaptor.forClass(AdjustStockCommand.class);
        verify(inventoryAppService).adjustStock(captor.capture());
        assertEquals(1L, captor.getValue().inventoryId());
        assertEquals(new BigDecimal("-5"), captor.getValue().adjustQty());
        assertEquals("COMPLETED", order.getStatus());
    }

    @Test
    void adjustInventory_zero_diff_skipped() {
        order.setStatus("REVIEWED");
        item.setDiffQty(BigDecimal.ZERO);

        when(stocktakeOrderMapper.selectById(1L)).thenReturn(order);
        when(stocktakeOrderItemMapper.selectList(any())).thenReturn(List.of(item));
        when(stocktakeOrderMapper.updateById(any())).thenReturn(1);

        stocktakeOrderService.adjustInventory(1L, 1L);

        verify(inventoryAppService, never()).adjustStock(any());
        assertEquals("COMPLETED", order.getStatus());
    }

    @Test
    void adjustInventory_null_diff_skipped() {
        order.setStatus("REVIEWED");
        item.setDiffQty(null);

        when(stocktakeOrderMapper.selectById(1L)).thenReturn(order);
        when(stocktakeOrderItemMapper.selectList(any())).thenReturn(List.of(item));
        when(stocktakeOrderMapper.updateById(any())).thenReturn(1);

        stocktakeOrderService.adjustInventory(1L, 1L);

        verify(inventoryAppService, never()).adjustStock(any());
    }

    @Test
    void adjustInventory_wrong_status_throws_400() {
        order.setStatus("PENDING_REVIEW");
        when(stocktakeOrderMapper.selectById(1L)).thenReturn(order);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> stocktakeOrderService.adjustInventory(1L, 1L));
        assertEquals(400, ex.getCode());
    }

    @Test
    void adjustInventory_nonexistent_throws_404() {
        when(stocktakeOrderMapper.selectById(999L)).thenReturn(null);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> stocktakeOrderService.adjustInventory(999L, 1L));
        assertEquals(404, ex.getCode());
    }

    // ======== getOrderDetail tests ========

    @Test
    void getOrderDetail_success() {
        when(stocktakeOrderMapper.selectById(1L)).thenReturn(order);

        StocktakeOrder result = stocktakeOrderService.getOrderDetail(1L);

        assertEquals(order, result);
    }

    @Test
    void getOrderDetail_nonexistent_throws_404() {
        when(stocktakeOrderMapper.selectById(999L)).thenReturn(null);

        assertThrows(BusinessException.class,
                () -> stocktakeOrderService.getOrderDetail(999L));
    }
}
