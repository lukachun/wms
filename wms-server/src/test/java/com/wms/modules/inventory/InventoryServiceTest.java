package com.wms.modules.inventory;

import com.wms.common.exception.BusinessException;
import com.wms.modules.inventory.mapper.InventoryLockMapper;
import com.wms.modules.inventory.mapper.InventoryMapper;
import com.wms.modules.inventory.mapper.InventoryTransactionMapper;
import com.wms.modules.inventory.model.entity.Inventory;
import com.wms.modules.inventory.model.entity.InventoryLock;
import com.wms.modules.inventory.service.InventoryServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InventoryServiceTest {

    @Mock
    private InventoryMapper inventoryMapper;

    @Mock
    private InventoryTransactionMapper transactionMapper;

    @Mock
    private InventoryLockMapper lockMapper;

    @InjectMocks
    private InventoryServiceImpl inventoryService;

    private Inventory existingInventory;

    @BeforeEach
    void setUp() {
        existingInventory = new Inventory();
        existingInventory.setId(1L);
        existingInventory.setWarehouseId(1L);
        existingInventory.setOwnerId(1L);
        existingInventory.setSkuId(100L);
        existingInventory.setLocationId(10L);
        existingInventory.setBatchNo("B001");
        existingInventory.setStockStatus("QUALIFIED");
        existingInventory.setQtyOnHand(new BigDecimal("100"));
        existingInventory.setQtyAvailable(new BigDecimal("80"));
        existingInventory.setQtyLocked(new BigDecimal("20"));
        existingInventory.setQtyInTransit(BigDecimal.ZERO);
        existingInventory.setVersion(0);
    }

    // ======== addStock tests ========

    @Test
    void addStock_existing_inventory_updates_qty() {
        when(inventoryMapper.selectOne(any())).thenReturn(existingInventory);
        when(inventoryMapper.updateById(any())).thenReturn(1);
        when(transactionMapper.insert(any())).thenReturn(1);

        inventoryService.addStock(1L, 1L, 100L, 10L, "B001",
                new BigDecimal("50"), "INBOUND", "IN001", 1L);

        assertEquals(new BigDecimal("150"), existingInventory.getQtyOnHand());
        assertEquals(new BigDecimal("130"), existingInventory.getQtyAvailable());
        verify(inventoryMapper).updateById(existingInventory);
        verify(transactionMapper).insert(any());
    }

    @Test
    void addStock_new_inventory_inserts_record() {
        when(inventoryMapper.selectOne(any())).thenReturn(null);
        when(inventoryMapper.insert(any())).thenReturn(1);
        when(transactionMapper.insert(any())).thenReturn(1);

        inventoryService.addStock(1L, 1L, 200L, 10L, "B002",
                new BigDecimal("30"), "INBOUND", "IN002", 1L);

        ArgumentCaptor<Inventory> captor = ArgumentCaptor.forClass(Inventory.class);
        verify(inventoryMapper).insert(captor.capture());
        Inventory inserted = captor.getValue();
        assertEquals(new BigDecimal("30"), inserted.getQtyOnHand());
        assertEquals(new BigDecimal("30"), inserted.getQtyAvailable());
        assertEquals(BigDecimal.ZERO, inserted.getQtyLocked());
    }

    @Test
    void addStock_optimistic_lock_failure_throws_409() {
        when(inventoryMapper.selectOne(any())).thenReturn(existingInventory);
        when(inventoryMapper.updateById(any())).thenReturn(0);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> inventoryService.addStock(1L, 1L, 100L, 10L, "B001",
                        new BigDecimal("50"), "INBOUND", "IN001", 1L));
        assertEquals(409, ex.getCode());
    }

    // ======== lockStock tests ========

    @Test
    void lockStock_success() {
        when(inventoryMapper.selectById(1L)).thenReturn(existingInventory);
        when(inventoryMapper.updateById(any())).thenReturn(1);
        when(lockMapper.insert(any())).thenReturn(1);
        when(transactionMapper.insert(any())).thenReturn(1);

        inventoryService.lockStock(1L, new BigDecimal("30"), "OUTBOUND", "OUT001");

        assertEquals(new BigDecimal("50"), existingInventory.getQtyAvailable());
        assertEquals(new BigDecimal("50"), existingInventory.getQtyLocked());

        ArgumentCaptor<InventoryLock> lockCaptor = ArgumentCaptor.forClass(InventoryLock.class);
        verify(lockMapper).insert(lockCaptor.capture());
        assertEquals("LOCKED", lockCaptor.getValue().getStatus());
        assertEquals(new BigDecimal("30"), lockCaptor.getValue().getLockedQty());
    }

    @Test
    void lockStock_insufficient_available_throws_400() {
        when(inventoryMapper.selectById(1L)).thenReturn(existingInventory);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> inventoryService.lockStock(1L, new BigDecimal("100"), "OUTBOUND", "OUT001"));
        assertEquals(400, ex.getCode());
        verify(inventoryMapper, never()).updateById(any());
    }

    @Test
    void lockStock_optimistic_lock_failure_throws_409() {
        when(inventoryMapper.selectById(1L)).thenReturn(existingInventory);
        when(inventoryMapper.updateById(any())).thenReturn(0);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> inventoryService.lockStock(1L, new BigDecimal("10"), "OUTBOUND", "OUT001"));
        assertEquals(409, ex.getCode());
    }

    // ======== deductLockedStock tests ========

    @Test
    void deductLockedStock_success() {
        when(inventoryMapper.selectById(1L)).thenReturn(existingInventory);
        when(inventoryMapper.updateById(any())).thenReturn(1);
        when(lockMapper.selectOne(any())).thenReturn(new InventoryLock());
        when(lockMapper.updateById(any())).thenReturn(1);
        when(transactionMapper.insert(any())).thenReturn(1);

        inventoryService.deductLockedStock(1L, new BigDecimal("20"), "OUTBOUND", "OUT001");

        assertEquals(new BigDecimal("80"), existingInventory.getQtyOnHand());
        assertEquals(BigDecimal.ZERO, existingInventory.getQtyLocked());
    }

    @Test
    void deductLockedStock_optimistic_lock_failure_throws_409() {
        when(inventoryMapper.selectById(1L)).thenReturn(existingInventory);
        when(inventoryMapper.updateById(any())).thenReturn(0);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> inventoryService.deductLockedStock(1L, new BigDecimal("20"), "OUTBOUND", "OUT001"));
        assertEquals(409, ex.getCode());
    }

    // ======== releaseLock tests ========

    @Test
    void releaseLock_success() {
        when(inventoryMapper.selectById(1L)).thenReturn(existingInventory);
        when(inventoryMapper.updateById(any())).thenReturn(1);
        when(lockMapper.selectOne(any())).thenReturn(new InventoryLock());
        when(lockMapper.updateById(any())).thenReturn(1);
        when(transactionMapper.insert(any())).thenReturn(1);

        inventoryService.releaseLock(1L, new BigDecimal("20"), "OUTBOUND", "OUT001");

        assertEquals(new BigDecimal("100"), existingInventory.getQtyAvailable());
        assertEquals(BigDecimal.ZERO, existingInventory.getQtyLocked());
    }

    // ======== freezeStock tests ========

    @Test
    void freezeStock_success() {
        when(inventoryMapper.selectById(1L)).thenReturn(existingInventory);
        when(inventoryMapper.updateById(any())).thenReturn(1);
        when(transactionMapper.insert(any())).thenReturn(1);

        inventoryService.freezeStock(1L, new BigDecimal("30"), "FREEZE", "FZ001");

        assertEquals(new BigDecimal("50"), existingInventory.getQtyAvailable());
        assertEquals(new BigDecimal("50"), existingInventory.getQtyLocked());
    }

    @Test
    void freezeStock_insufficient_available_throws_400() {
        when(inventoryMapper.selectById(1L)).thenReturn(existingInventory);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> inventoryService.freezeStock(1L, new BigDecimal("100"), "FREEZE", "FZ001"));
        assertEquals(400, ex.getCode());
    }

    // ======== unfreezeStock tests ========

    @Test
    void unfreezeStock_success() {
        when(inventoryMapper.selectById(1L)).thenReturn(existingInventory);
        when(inventoryMapper.updateById(any())).thenReturn(1);
        when(transactionMapper.insert(any())).thenReturn(1);

        inventoryService.unfreezeStock(1L, new BigDecimal("20"), "UNFREEZE", "FZ001");

        assertEquals(new BigDecimal("100"), existingInventory.getQtyAvailable());
        assertEquals(BigDecimal.ZERO, existingInventory.getQtyLocked());
    }

    // ======== adjustStock tests ========

    @Test
    void adjustStock_positive_adjustment() {
        when(inventoryMapper.selectById(1L)).thenReturn(existingInventory);
        when(inventoryMapper.updateById(any())).thenReturn(1);
        when(transactionMapper.insert(any())).thenReturn(1);

        inventoryService.adjustStock(1L, new BigDecimal("10"), "ST001", 1L);

        assertEquals(new BigDecimal("110"), existingInventory.getQtyOnHand());
        assertEquals(new BigDecimal("90"), existingInventory.getQtyAvailable());
    }

    @Test
    void adjustStock_negative_adjustment() {
        when(inventoryMapper.selectById(1L)).thenReturn(existingInventory);
        when(inventoryMapper.updateById(any())).thenReturn(1);
        when(transactionMapper.insert(any())).thenReturn(1);

        inventoryService.adjustStock(1L, new BigDecimal("-10"), "ST001", 1L);

        assertEquals(new BigDecimal("90"), existingInventory.getQtyOnHand());
        assertEquals(new BigDecimal("70"), existingInventory.getQtyAvailable());
    }

    // ======== common error tests ========

    @Test
    void operations_on_nonexistent_inventory_throw_404() {
        when(inventoryMapper.selectById(999L)).thenReturn(null);

        assertThrows(BusinessException.class,
                () -> inventoryService.lockStock(999L, BigDecimal.TEN, "OUTBOUND", "OUT001"));
        assertThrows(BusinessException.class,
                () -> inventoryService.freezeStock(999L, BigDecimal.TEN, "FREEZE", "FZ001"));
        assertThrows(BusinessException.class,
                () -> inventoryService.adjustStock(999L, BigDecimal.TEN, "ST001", 1L));
    }
}
