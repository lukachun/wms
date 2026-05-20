package com.wms.stocktake;

import com.wms.inventory.application.InventoryApplicationService;
import com.wms.inventory.application.dto.AdjustStockCommand;
import com.wms.inventory.application.dto.InventoryView;
import com.wms.shared.exception.BusinessException;
import com.wms.stocktake.application.StocktakeApplicationService;
import com.wms.stocktake.application.dto.CreateStocktakeCommand;
import com.wms.stocktake.domain.model.CountEntry;
import com.wms.stocktake.domain.model.StocktakeOrder;
import com.wms.stocktake.domain.model.StocktakeOrderItem;
import com.wms.stocktake.domain.model.StocktakeStatus;
import com.wms.stocktake.domain.repository.StocktakeOrderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StocktakeApplicationServiceTest {

    @Mock
    private StocktakeOrderRepository orderRepository;

    @Mock
    private InventoryApplicationService inventoryAppService;

    private StocktakeApplicationService service;

    @BeforeEach
    void setUp() {
        service = new StocktakeApplicationService(orderRepository, inventoryAppService);
    }

    // ======== createOrder tests ========

    @Test
    void createOrder_generates_order_and_snapshots_inventory() {
        InventoryView inv = new InventoryView(1L, 1L, 1L, 100L, 10L, "B001", "QUALIFIED",
            new BigDecimal("100"), new BigDecimal("100"), BigDecimal.ZERO, BigDecimal.ZERO);

        when(inventoryAppService.findByWarehouseAndLocation(1L, 10L)).thenReturn(List.of(inv));
        when(orderRepository.save(any())).thenAnswer(invocation -> {
            StocktakeOrder o = invocation.getArgument(0);
            o.setId(1L);
            return o;
        });

        CreateStocktakeCommand cmd = new CreateStocktakeCommand(1L, "PARTIAL", "BLIND", "test", List.of(10L));
        Map<String, Object> result = service.createOrder(cmd);

        assertNotNull(result.get("orderNo"));
        assertTrue(result.get("orderNo").toString().startsWith("ST"));
        assertEquals("CREATED", result.get("status"));
        verify(orderRepository, times(2)).save(any());
    }

    @Test
    void createOrder_no_inventory_creates_order_with_no_items() {
        when(inventoryAppService.findByWarehouseAndLocation(1L, 10L)).thenReturn(List.of());
        when(orderRepository.save(any())).thenAnswer(invocation -> {
            StocktakeOrder o = invocation.getArgument(0);
            o.setId(1L);
            return o;
        });

        CreateStocktakeCommand cmd = new CreateStocktakeCommand(1L, "FULL", "BLIND", null, List.of(10L));
        Map<String, Object> result = service.createOrder(cmd);

        assertNotNull(result);
        assertEquals("CREATED", result.get("status"));
    }

    // ======== countItems tests ========

    @Test
    void countItems_all_counted_transitions_to_pending_review() {
        StocktakeOrderItem item = StocktakeOrderItem.reconstitute(
            10L, 1L, 10L, 100L, "B001", new BigDecimal("100"),
            null, null, null, "CREATED", LocalDateTime.now(), LocalDateTime.now());
        StocktakeOrder order = StocktakeOrder.reconstitute(
            1L, "ST20260501", 1L, "PARTIAL", "BLIND",
            StocktakeStatus.CREATED, null, null,
            LocalDateTime.now(), LocalDateTime.now(), 0, List.of(item));

        when(orderRepository.findById(1L)).thenReturn(Optional.of(order));

        List<CountEntry> counts = List.of(new CountEntry(10L, new BigDecimal("95")));
        service.countItems(1L, counts);

        verify(orderRepository).save(any());
        assertEquals(StocktakeStatus.PENDING_REVIEW, order.getStatus());
    }

    @Test
    void countItems_nonexistent_order_throws_404() {
        when(orderRepository.findById(999L)).thenReturn(Optional.empty());

        BusinessException ex = assertThrows(BusinessException.class,
            () -> service.countItems(999L, List.of()));
        assertEquals(404, ex.getCode());
    }

    @Test
    void countItems_invalid_item_throws_400() {
        StocktakeOrderItem item = StocktakeOrderItem.reconstitute(
            10L, 1L, 10L, 100L, "B001", new BigDecimal("100"),
            null, null, null, "CREATED", LocalDateTime.now(), LocalDateTime.now());
        StocktakeOrder order = StocktakeOrder.reconstitute(
            1L, "ST20260501", 1L, "PARTIAL", "BLIND",
            StocktakeStatus.CREATED, null, null,
            LocalDateTime.now(), LocalDateTime.now(), 0, List.of(item));

        when(orderRepository.findById(1L)).thenReturn(Optional.of(order));

        List<CountEntry> counts = List.of(new CountEntry(99L, BigDecimal.TEN));
        BusinessException ex = assertThrows(BusinessException.class,
            () -> service.countItems(1L, counts));
        assertEquals(400, ex.getCode());
    }

    // ======== reviewOrder tests ========

    @Test
    void reviewOrder_success() {
        StocktakeOrder order = StocktakeOrder.reconstitute(
            1L, "ST20260501", 1L, "PARTIAL", "BLIND",
            StocktakeStatus.PENDING_REVIEW, null, null,
            LocalDateTime.now(), LocalDateTime.now(), 0, List.of());

        when(orderRepository.findById(1L)).thenReturn(Optional.of(order));

        service.reviewOrder(1L);

        verify(orderRepository).save(any());
        assertEquals(StocktakeStatus.REVIEWED, order.getStatus());
    }

    @Test
    void reviewOrder_wrong_status_throws_400() {
        StocktakeOrder order = StocktakeOrder.reconstitute(
            1L, "ST20260501", 1L, "PARTIAL", "BLIND",
            StocktakeStatus.CREATED, null, null,
            LocalDateTime.now(), LocalDateTime.now(), 0, List.of());

        when(orderRepository.findById(1L)).thenReturn(Optional.of(order));

        BusinessException ex = assertThrows(BusinessException.class,
            () -> service.reviewOrder(1L));
        assertEquals(400, ex.getCode());
    }

    @Test
    void reviewOrder_nonexistent_throws_404() {
        when(orderRepository.findById(999L)).thenReturn(Optional.empty());

        BusinessException ex = assertThrows(BusinessException.class,
            () -> service.reviewOrder(999L));
        assertEquals(404, ex.getCode());
    }

    // ======== adjustInventory tests ========

    @Test
    void adjustInventory_with_diff_calls_adjustStock() {
        StocktakeOrderItem item = StocktakeOrderItem.reconstitute(
            10L, 1L, 10L, 100L, "B001", new BigDecimal("100"),
            new BigDecimal("95"), new BigDecimal("-5"), null, "COUNTED",
            LocalDateTime.now(), LocalDateTime.now());
        StocktakeOrder order = StocktakeOrder.reconstitute(
            1L, "ST20260501", 1L, "PARTIAL", "BLIND",
            StocktakeStatus.REVIEWED, null, null,
            LocalDateTime.now(), LocalDateTime.now(), 0, List.of(item));

        InventoryView invView = new InventoryView(1L, 1L, 1L, 100L, 10L, "B001", "QUALIFIED",
            new BigDecimal("100"), new BigDecimal("100"), BigDecimal.ZERO, BigDecimal.ZERO);

        when(orderRepository.findById(1L)).thenReturn(Optional.of(order));
        when(inventoryAppService.findByWarehouseSkuLocationBatch(1L, 100L, 10L, "B001")).thenReturn(invView);

        service.adjustInventory(1L, 1L);

        ArgumentCaptor<AdjustStockCommand> captor = ArgumentCaptor.forClass(AdjustStockCommand.class);
        verify(inventoryAppService).adjustStock(captor.capture());
        assertEquals(1L, captor.getValue().inventoryId());
        assertEquals(new BigDecimal("-5"), captor.getValue().adjustQty());
        assertEquals(StocktakeStatus.COMPLETED, order.getStatus());
    }

    @Test
    void adjustInventory_zero_diff_skipped() {
        StocktakeOrderItem item = StocktakeOrderItem.reconstitute(
            10L, 1L, 10L, 100L, "B001", new BigDecimal("100"),
            new BigDecimal("100"), BigDecimal.ZERO, null, "COUNTED",
            LocalDateTime.now(), LocalDateTime.now());
        StocktakeOrder order = StocktakeOrder.reconstitute(
            1L, "ST20260501", 1L, "PARTIAL", "BLIND",
            StocktakeStatus.REVIEWED, null, null,
            LocalDateTime.now(), LocalDateTime.now(), 0, List.of(item));

        when(orderRepository.findById(1L)).thenReturn(Optional.of(order));

        service.adjustInventory(1L, 1L);

        verify(inventoryAppService, never()).adjustStock(any());
        assertEquals(StocktakeStatus.COMPLETED, order.getStatus());
    }

    @Test
    void adjustInventory_wrong_status_throws_400() {
        StocktakeOrder order = StocktakeOrder.reconstitute(
            1L, "ST20260501", 1L, "PARTIAL", "BLIND",
            StocktakeStatus.PENDING_REVIEW, null, null,
            LocalDateTime.now(), LocalDateTime.now(), 0, List.of());

        when(orderRepository.findById(1L)).thenReturn(Optional.of(order));

        BusinessException ex = assertThrows(BusinessException.class,
            () -> service.adjustInventory(1L, 1L));
        assertEquals(400, ex.getCode());
    }

    @Test
    void adjustInventory_nonexistent_throws_404() {
        when(orderRepository.findById(999L)).thenReturn(Optional.empty());

        BusinessException ex = assertThrows(BusinessException.class,
            () -> service.adjustInventory(999L, 1L));
        assertEquals(404, ex.getCode());
    }
}
