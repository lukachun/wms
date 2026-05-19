package com.wms.inventory.application;

import com.wms.inventory.application.dto.*;
import com.wms.inventory.domain.model.*;
import com.wms.inventory.domain.repository.InventoryRepository;
import com.wms.shared.exception.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InventoryApplicationServiceTest {

    @Mock
    private InventoryRepository inventoryRepository;

    private InventoryApplicationService service;

    @BeforeEach
    void setUp() {
        service = new InventoryApplicationService(inventoryRepository);
    }

    private Inventory createTestInventory(int qty) {
        Inventory inv = Inventory.create(1L, 1L, 100L, 10L, "B001", StockStatus.QUALIFIED);
        inv.addStock(Quantity.of(qty));
        setField(inv, "id", 1L);
        return inv;
    }

    private void setField(Object target, String fieldName, Object value) {
        try {
            Field field = target.getClass().getDeclaredField(fieldName);
            field.setAccessible(true);
            field.set(target, value);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    // ======== addStock tests ========

    @Test
    void addStock_existing_inventory_updates_qty() {
        Inventory existing = createTestInventory(80);
        when(inventoryRepository.findByUniqueKey(1L, 100L, 10L, "B001", StockStatus.QUALIFIED))
            .thenReturn(Optional.of(existing));
        when(inventoryRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        service.addStock(new AddStockCommand(1L, 1L, 100L, 10L, "B001",
            new BigDecimal("20"), "INBOUND", "IN001", 1L));

        assertEquals(Quantity.of(100), existing.getQtyOnHand());
        verify(inventoryRepository).save(existing);
        verify(inventoryRepository).saveTransaction(any());
    }

    @Test
    void addStock_new_inventory_creates_record() {
        when(inventoryRepository.findByUniqueKey(1L, 200L, 10L, "B002", StockStatus.QUALIFIED))
            .thenReturn(Optional.empty());
        when(inventoryRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        service.addStock(new AddStockCommand(1L, 1L, 200L, 10L, "B002",
            new BigDecimal("50"), "INBOUND", "IN002", 1L));

        verify(inventoryRepository).save(argThat(inv -> inv.getQtyOnHand().equals(Quantity.of(50))));
    }

    // ======== lockStock tests ========

    @Test
    void lockStock_success() {
        Inventory inv = createTestInventory(100);
        when(inventoryRepository.findById(1L)).thenReturn(Optional.of(inv));
        when(inventoryRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        service.lockStock(new LockStockCommand(1L, new BigDecimal("30"), "OUTBOUND", "OUT001"));

        assertEquals(Quantity.of(70), inv.getQtyAvailable());
        verify(inventoryRepository).saveLock(any());
        verify(inventoryRepository).saveTransaction(any());
    }

    @Test
    void lockStock_not_found_throws_404() {
        when(inventoryRepository.findById(999L)).thenReturn(Optional.empty());

        BusinessException ex = assertThrows(BusinessException.class,
            () -> service.lockStock(new LockStockCommand(999L, BigDecimal.TEN, "OUT", "O1")));
        assertEquals(404, ex.getCode());
    }

    @Test
    void lockStock_insufficient_throws_400() {
        Inventory inv = createTestInventory(10);
        when(inventoryRepository.findById(1L)).thenReturn(Optional.of(inv));

        BusinessException ex = assertThrows(BusinessException.class,
            () -> service.lockStock(new LockStockCommand(1L, new BigDecimal("100"), "OUT", "O1")));
        assertEquals(400, ex.getCode());
    }

    // ======== freezeStock tests ========

    @Test
    void freezeStock_success() {
        Inventory inv = createTestInventory(100);
        when(inventoryRepository.findById(1L)).thenReturn(Optional.of(inv));
        when(inventoryRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        service.freezeStock(new FreezeStockCommand(1L, new BigDecimal("20"), "FREEZE", "test"));

        assertEquals(Quantity.of(80), inv.getQtyAvailable());
        assertEquals(Quantity.of(20), inv.getQtyLocked());
    }

    // ======== adjustStock tests ========

    @Test
    void adjustStock_positive() {
        Inventory inv = createTestInventory(100);
        when(inventoryRepository.findById(1L)).thenReturn(Optional.of(inv));
        when(inventoryRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        service.adjustStock(new AdjustStockCommand(1L, new BigDecimal("10"), "ST001", 1L));

        assertEquals(Quantity.of(110), inv.getQtyOnHand());
    }

    @Test
    void adjustStock_negative() {
        Inventory inv = createTestInventory(100);
        when(inventoryRepository.findById(1L)).thenReturn(Optional.of(inv));
        when(inventoryRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        service.adjustStock(new AdjustStockCommand(1L, new BigDecimal("-10"), "ST001", 1L));

        assertEquals(Quantity.of(90), inv.getQtyOnHand());
    }
}
