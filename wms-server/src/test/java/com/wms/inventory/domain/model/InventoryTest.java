package com.wms.inventory.domain.model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;

class InventoryTest {

    private Inventory inventory;

    @BeforeEach
    void setUp() {
        inventory = Inventory.create(1L, 1L, 100L, 10L, "B001", StockStatus.QUALIFIED);
        inventory.addStock(Quantity.of(100));
    }

    @Test
    void addStock_increases_onHand_and_available() {
        inventory.addStock(Quantity.of(50));
        assertEquals(Quantity.of(150), inventory.getQtyOnHand());
        assertEquals(Quantity.of(150), inventory.getQtyAvailable());
    }

    @Test
    void lock_decreases_available_increases_locked() {
        InventoryLock lock = inventory.lock(Quantity.of(30), "OUTBOUND", "OUT001");
        assertEquals(Quantity.of(70), inventory.getQtyAvailable());
        assertEquals(Quantity.of(30), inventory.getQtyLocked());
        assertEquals(Quantity.of(30), lock.getLockedQty());
        assertEquals(LockStatus.LOCKED, lock.getStatus());
    }

    @Test
    void lock_insufficient_available_throws() {
        assertThrows(IllegalArgumentException.class,
            () -> inventory.lock(Quantity.of(200), "OUTBOUND", "OUT001"));
    }

    @Test
    void deductLocked_decreases_onHand_and_locked() {
        inventory.lock(Quantity.of(30), "OUTBOUND", "OUT001");
        inventory.deductLocked(Quantity.of(30));
        assertEquals(Quantity.of(70), inventory.getQtyOnHand());
        assertEquals(Quantity.ZERO, inventory.getQtyLocked());
    }

    @Test
    void releaseLock_moves_locked_back_to_available() {
        inventory.lock(Quantity.of(30), "OUTBOUND", "OUT001");
        inventory.releaseLock(Quantity.of(30));
        assertEquals(Quantity.of(100), inventory.getQtyAvailable());
        assertEquals(Quantity.ZERO, inventory.getQtyLocked());
    }

    @Test
    void freeze_decreases_available_increases_frozen() {
        inventory.freeze(Quantity.of(20));
        assertEquals(Quantity.of(80), inventory.getQtyAvailable());
        assertEquals(Quantity.of(20), inventory.getQtyFrozen());
    }

    @Test
    void freeze_insufficient_available_throws() {
        assertThrows(IllegalArgumentException.class,
            () -> inventory.freeze(Quantity.of(200)));
    }

    @Test
    void unfreeze_moves_frozen_back_to_available() {
        inventory.freeze(Quantity.of(20));
        inventory.unfreeze(Quantity.of(20));
        assertEquals(Quantity.of(100), inventory.getQtyAvailable());
        assertEquals(Quantity.ZERO, inventory.getQtyFrozen());
    }

    @Test
    void adjust_positive_increases_onHand_and_available() {
        inventory.adjust(Quantity.of(10));
        assertEquals(Quantity.of(110), inventory.getQtyOnHand());
        assertEquals(Quantity.of(110), inventory.getQtyAvailable());
    }

    @Test
    void adjustNegative_decreases_onHand_and_available() {
        inventory.adjustNegative(Quantity.of(10));
        assertEquals(Quantity.of(90), inventory.getQtyOnHand());
        assertEquals(Quantity.of(90), inventory.getQtyAvailable());
    }

    @Test
    void create_initializes_all_quantities_to_zero() {
        Inventory fresh = Inventory.create(1L, 1L, 200L, 20L, "B002", StockStatus.QUALIFIED);
        assertEquals(Quantity.ZERO, fresh.getQtyOnHand());
        assertEquals(Quantity.ZERO, fresh.getQtyAvailable());
        assertEquals(Quantity.ZERO, fresh.getQtyLocked());
        assertEquals(Quantity.ZERO, fresh.getQtyFrozen());
    }
}
