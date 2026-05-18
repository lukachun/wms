# WMS DDD Refactoring — Phase 0 + Phase 1 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Clean up infrastructure duplication (Phase 0), then convert the Inventory module from anemic-model layered architecture to DDD with rich domain model, repository pattern, and application service (Phase 1).

**Architecture:** Domain objects are pure Java (no framework annotations). Persistence uses separate PO classes with MyBatis-Plus. Repository implementations convert between domain and PO. Application Service orchestrates use cases and owns transaction boundaries. Cross-context callers depend on the Application Service interface only.

**Tech Stack:** Java 17, Spring Boot 3.2, MyBatis-Plus 3.5, H2 (test), JUnit 5 + Mockito

---

## File Structure

### Phase 0 — Files to DELETE

- `src/main/java/com/wms/common/` (entire directory — 3 files)
- `src/main/java/com/wms/config/MybatisPlusConfig.java`
- `src/main/java/com/wms/config/SecurityConfig.java`

### Phase 0 — Files to KEEP (in `shared/`)

- `src/main/java/com/wms/shared/exception/BusinessException.java`
- `src/main/java/com/wms/shared/exception/GlobalExceptionHandler.java`
- `src/main/java/com/wms/shared/result/R.java`
- `src/main/java/com/wms/shared/infrastructure/MybatisPlusConfig.java`
- `src/main/java/com/wms/shared/infrastructure/SecurityConfig.java`
- `src/main/java/com/wms/shared/infrastructure/MyMetaObjectHandler.java`
- `src/main/java/com/wms/shared/domain/BaseEntity.java` (will be cleaned of MP annotations)
- `src/main/java/com/wms/shared/domain/AggregateRoot.java`

### Phase 1 — New files (Inventory DDD)

```
src/main/java/com/wms/inventory/
├── domain/
│   ├── model/
│   │   ├── Inventory.java              ← Aggregate Root (rich model)
│   │   ├── InventoryLock.java          ← Entity
│   │   ├── InventoryTransaction.java   ← Entity
│   │   ├── Quantity.java               ← Value Object
│   │   ├── StockStatus.java            ← Value Object (enum)
│   │   └── LockStatus.java             ← Value Object (enum)
│   └── repository/
│       └── InventoryRepository.java    ← Interface
├── application/
│   ├── InventoryApplicationService.java ← Use case orchestration
│   └── dto/
│       ├── AddStockCommand.java
│       ├── LockStockCommand.java
│       ├── DeductStockCommand.java
│       ├── ReleaseStockCommand.java
│       ├── FreezeStockCommand.java
│       ├── UnfreezeStockCommand.java
│       ├── AdjustStockCommand.java
│       ├── InventoryView.java
│       └── InventoryTransactionView.java
├── infrastructure/
│   └── persistence/
│       ├── InventoryRepositoryImpl.java
│       ├── mapper/
│       │   ├── InventoryMapper.java
│       │   ├── InventoryLockMapper.java
│       │   └── InventoryTransactionMapper.java
│       └── po/
│           ├── InventoryPO.java
│           ├── InventoryLockPO.java
│           └── InventoryTransactionPO.java
└── interfaces/
    └── rest/
        ├── InventoryController.java
        └── dto/
            ├── InventoryQueryParam.java
            ├── FreezeRequest.java
            ├── UnfreezeRequest.java
            └── AdjustRequest.java
```

### Phase 1 — Files to DELETE (old inventory module)

- `src/main/java/com/wms/modules/inventory/` (entire directory)

### Phase 1 — Files to MODIFY

- `src/main/java/com/wms/WmsApplication.java` (MapperScan update)
- `src/main/java/com/wms/modules/inbound/service/InboundOrderServiceImpl.java` (import change)
- `src/main/java/com/wms/modules/outbound/service/OutboundOrderServiceImpl.java` (import change + use app service)
- `src/main/java/com/wms/modules/stocktake/service/StocktakeOrderServiceImpl.java` (import change + use app service)

### Phase 1 — Test files

```
src/test/java/com/wms/inventory/
├── domain/
│   └── model/
│       ├── InventoryTest.java          ← Unit tests for aggregate root
│       └── QuantityTest.java           ← Unit tests for value object
├── application/
│   └── InventoryApplicationServiceTest.java ← Unit tests with mocked repo
└── interfaces/
    └── rest/
        └── InventoryControllerIntegrationTest.java ← Integration test (replaces old)
```

---

## Phase 0: Clean Infrastructure Duplication

### Task 1: Migrate all imports from `com.wms.common` to `com.wms.shared`

**Files:**
- Modify: All 20+ files importing from `com.wms.common.*` (see list below)
- Delete: `src/main/java/com/wms/common/` (entire directory)
- Delete: `src/main/java/com/wms/config/MybatisPlusConfig.java`
- Delete: `src/main/java/com/wms/config/SecurityConfig.java`

- [ ] **Step 1: Replace all `com.wms.common.exception.BusinessException` imports with `com.wms.shared.exception.BusinessException`**

Run:
```bash
cd wms-server
find src -name "*.java" -exec sed -i '' 's/import com.wms.common.exception.BusinessException/import com.wms.shared.exception.BusinessException/g' {} +
```

Files affected:
- `src/main/java/com/wms/modules/inventory/service/InventoryServiceImpl.java`
- `src/main/java/com/wms/modules/inbound/service/InboundOrderServiceImpl.java`
- `src/main/java/com/wms/modules/inbound/service/PutawayTaskServiceImpl.java`
- `src/main/java/com/wms/modules/outbound/service/OutboundOrderServiceImpl.java`
- `src/main/java/com/wms/modules/stocktake/service/StocktakeOrderServiceImpl.java`
- `src/main/java/com/wms/modules/auth/service/AuthService.java`
- `src/test/java/com/wms/modules/inventory/InventoryServiceTest.java`
- `src/test/java/com/wms/modules/inbound/InboundOrderServiceTest.java`
- `src/test/java/com/wms/modules/inbound/PutawayTaskServiceTest.java`
- `src/test/java/com/wms/modules/outbound/OutboundOrderServiceTest.java`
- `src/test/java/com/wms/modules/stocktake/StocktakeOrderServiceTest.java`
- `src/test/java/com/wms/modules/auth/AuthServiceTest.java`

- [ ] **Step 2: Replace all `com.wms.common.result.R` imports with `com.wms.shared.result.R`**

Run:
```bash
cd wms-server
find src -name "*.java" -exec sed -i '' 's/import com.wms.common.result.R/import com.wms.shared.result.R/g' {} +
```

Files affected:
- All controllers (AuthController, InventoryController, InboundOrderController, PutawayTaskController, OutboundOrderController, PickTaskController, StocktakeOrderController, WarehouseController, WarehouseZoneController, WarehouseLocationController, OwnerController, SupplierController, CustomerController, SkuController)

- [ ] **Step 3: Delete `com.wms.common` package and duplicate config files**

Run:
```bash
cd wms-server
rm -rf src/main/java/com/wms/common
rm src/main/java/com/wms/config/MybatisPlusConfig.java
rm src/main/java/com/wms/config/SecurityConfig.java
```

Keep `config/MyMetaObjectHandler.java` — it has no duplicate in shared yet.

- [ ] **Step 4: Move MyMetaObjectHandler to shared infrastructure**

The `config/MyMetaObjectHandler.java` duplicates `shared/infrastructure/MyMetaObjectHandler.java`. Delete the `config/` one if `shared` already has it. Verify:

Run:
```bash
cd wms-server
diff src/main/java/com/wms/config/MyMetaObjectHandler.java src/main/java/com/wms/shared/infrastructure/MyMetaObjectHandler.java
```

If they're equivalent, delete:
```bash
rm src/main/java/com/wms/config/MyMetaObjectHandler.java
rmdir src/main/java/com/wms/config 2>/dev/null || true
```

- [ ] **Step 5: Verify compilation**

Run:
```bash
cd wms-server
mvn compile -q
```

Expected: BUILD SUCCESS

- [ ] **Step 6: Run all tests**

Run:
```bash
cd wms-server
mvn test
```

Expected: All tests pass. If any fail due to import issues, fix the remaining import statements.

- [ ] **Step 7: Commit**

```bash
cd wms-server
git add -A
git commit -m "refactor: unify common/shared packages, remove duplicate infrastructure

Remove com.wms.common (BusinessException, R, GlobalExceptionHandler) and
com.wms.config (MybatisPlusConfig, SecurityConfig, MyMetaObjectHandler).
All code now uses com.wms.shared exclusively.

Co-Authored-By: Claude Opus 4.6 (1M context) <noreply@anthropic.com>"
```

---

## Phase 1: Inventory DDD

### Task 2: Create Value Objects (Quantity, StockStatus, LockStatus)

**Files:**
- Create: `src/main/java/com/wms/inventory/domain/model/Quantity.java`
- Create: `src/main/java/com/wms/inventory/domain/model/StockStatus.java`
- Create: `src/main/java/com/wms/inventory/domain/model/LockStatus.java`
- Test: `src/test/java/com/wms/inventory/domain/model/QuantityTest.java`

- [ ] **Step 1: Write failing tests for Quantity value object**

Create `src/test/java/com/wms/inventory/domain/model/QuantityTest.java`:

```java
package com.wms.inventory.domain.model;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class QuantityTest {

    @Test
    void of_positive_value_creates_quantity() {
        Quantity qty = Quantity.of(10);
        assertEquals(new BigDecimal("10"), qty.value());
    }

    @Test
    void of_zero_creates_quantity() {
        Quantity qty = Quantity.ZERO;
        assertEquals(BigDecimal.ZERO, qty.value());
    }

    @Test
    void of_negative_throws_exception() {
        assertThrows(IllegalArgumentException.class, () -> Quantity.of(-1));
    }

    @Test
    void of_null_throws_exception() {
        assertThrows(NullPointerException.class, () -> Quantity.of((BigDecimal) null));
    }

    @Test
    void add_returns_sum() {
        Quantity a = Quantity.of(10);
        Quantity b = Quantity.of(5);
        assertEquals(Quantity.of(15), a.add(b));
    }

    @Test
    void subtract_returns_difference() {
        Quantity a = Quantity.of(10);
        Quantity b = Quantity.of(3);
        assertEquals(Quantity.of(7), a.subtract(b));
    }

    @Test
    void subtract_below_zero_throws_exception() {
        Quantity a = Quantity.of(3);
        Quantity b = Quantity.of(5);
        assertThrows(IllegalArgumentException.class, () -> a.subtract(b));
    }

    @Test
    void lessThan_returns_true_when_smaller() {
        assertTrue(Quantity.of(3).lessThan(Quantity.of(5)));
        assertFalse(Quantity.of(5).lessThan(Quantity.of(3)));
        assertFalse(Quantity.of(5).lessThan(Quantity.of(5)));
    }

    @Test
    void negate_returns_negative_big_decimal() {
        Quantity qty = Quantity.of(10);
        assertEquals(new BigDecimal("-10"), qty.negate());
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run:
```bash
cd wms-server
mvn test -Dtest="com.wms.inventory.domain.model.QuantityTest" -pl .
```

Expected: FAIL — class `Quantity` not found.

- [ ] **Step 3: Implement Quantity value object**

Create `src/main/java/com/wms/inventory/domain/model/Quantity.java`:

```java
package com.wms.inventory.domain.model;

import java.math.BigDecimal;
import java.util.Objects;

public record Quantity(BigDecimal value) {

    public static final Quantity ZERO = new Quantity(BigDecimal.ZERO);

    public Quantity {
        Objects.requireNonNull(value, "Quantity value must not be null");
        if (value.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Quantity must be non-negative: " + value);
        }
    }

    public static Quantity of(int value) {
        return new Quantity(BigDecimal.valueOf(value));
    }

    public static Quantity of(BigDecimal value) {
        return new Quantity(value);
    }

    public boolean lessThan(Quantity other) {
        return this.value.compareTo(other.value) < 0;
    }

    public Quantity add(Quantity other) {
        return new Quantity(this.value.add(other.value));
    }

    public Quantity subtract(Quantity other) {
        BigDecimal result = this.value.subtract(other.value);
        if (result.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException(
                "Cannot subtract " + other.value + " from " + this.value + ": result would be negative");
        }
        return new Quantity(result);
    }

    public BigDecimal negate() {
        return this.value.negate();
    }
}
```

- [ ] **Step 4: Create StockStatus enum**

Create `src/main/java/com/wms/inventory/domain/model/StockStatus.java`:

```java
package com.wms.inventory.domain.model;

public enum StockStatus {
    QUALIFIED,
    FROZEN,
    DAMAGED;
}
```

- [ ] **Step 5: Create LockStatus enum**

Create `src/main/java/com/wms/inventory/domain/model/LockStatus.java`:

```java
package com.wms.inventory.domain.model;

public enum LockStatus {
    LOCKED,
    CONSUMED,
    RELEASED;
}
```

- [ ] **Step 6: Run Quantity tests**

Run:
```bash
cd wms-server
mvn test -Dtest="com.wms.inventory.domain.model.QuantityTest" -pl .
```

Expected: All tests PASS.

- [ ] **Step 7: Commit**

```bash
cd wms-server
git add src/main/java/com/wms/inventory/domain/model/Quantity.java \
        src/main/java/com/wms/inventory/domain/model/StockStatus.java \
        src/main/java/com/wms/inventory/domain/model/LockStatus.java \
        src/test/java/com/wms/inventory/domain/model/QuantityTest.java
git commit -m "feat(inventory): add Value Objects — Quantity, StockStatus, LockStatus

Quantity is an immutable record that enforces non-negative invariant.
StockStatus and LockStatus are enums replacing magic strings.

Co-Authored-By: Claude Opus 4.6 (1M context) <noreply@anthropic.com>"
```

---

### Task 3: Create Inventory Aggregate Root (domain model)

**Files:**
- Create: `src/main/java/com/wms/inventory/domain/model/Inventory.java`
- Create: `src/main/java/com/wms/inventory/domain/model/InventoryLock.java`
- Create: `src/main/java/com/wms/inventory/domain/model/InventoryTransaction.java`
- Test: `src/test/java/com/wms/inventory/domain/model/InventoryTest.java`

- [ ] **Step 1: Write failing tests for Inventory aggregate root**

Create `src/test/java/com/wms/inventory/domain/model/InventoryTest.java`:

```java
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

    // ======== addStock tests ========

    @Test
    void addStock_increases_onHand_and_available() {
        inventory.addStock(Quantity.of(50));
        assertEquals(Quantity.of(150), inventory.getQtyOnHand());
        assertEquals(Quantity.of(150), inventory.getQtyAvailable());
    }

    // ======== lock tests ========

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

    // ======== deductLocked tests ========

    @Test
    void deductLocked_decreases_onHand_and_locked() {
        inventory.lock(Quantity.of(30), "OUTBOUND", "OUT001");
        inventory.deductLocked(Quantity.of(30));

        assertEquals(Quantity.of(70), inventory.getQtyOnHand());
        assertEquals(Quantity.ZERO, inventory.getQtyLocked());
    }

    // ======== releaseLock tests ========

    @Test
    void releaseLock_moves_locked_back_to_available() {
        inventory.lock(Quantity.of(30), "OUTBOUND", "OUT001");
        inventory.releaseLock(Quantity.of(30));

        assertEquals(Quantity.of(100), inventory.getQtyAvailable());
        assertEquals(Quantity.ZERO, inventory.getQtyLocked());
    }

    // ======== freeze tests ========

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

    // ======== unfreeze tests ========

    @Test
    void unfreeze_moves_frozen_back_to_available() {
        inventory.freeze(Quantity.of(20));
        inventory.unfreeze(Quantity.of(20));
        assertEquals(Quantity.of(100), inventory.getQtyAvailable());
        assertEquals(Quantity.ZERO, inventory.getQtyFrozen());
    }

    // ======== adjust tests ========

    @Test
    void adjust_positive_increases_onHand_and_available() {
        inventory.adjust(Quantity.of(10));
        assertEquals(Quantity.of(110), inventory.getQtyOnHand());
        assertEquals(Quantity.of(110), inventory.getQtyAvailable());
    }

    @Test
    void adjust_negative_decreases_onHand_and_available() {
        inventory.adjustNegative(Quantity.of(10));
        assertEquals(Quantity.of(90), inventory.getQtyOnHand());
        assertEquals(Quantity.of(90), inventory.getQtyAvailable());
    }

    // ======== factory tests ========

    @Test
    void create_initializes_all_quantities_to_zero() {
        Inventory fresh = Inventory.create(1L, 1L, 200L, 20L, "B002", StockStatus.QUALIFIED);
        assertEquals(Quantity.ZERO, fresh.getQtyOnHand());
        assertEquals(Quantity.ZERO, fresh.getQtyAvailable());
        assertEquals(Quantity.ZERO, fresh.getQtyLocked());
        assertEquals(Quantity.ZERO, fresh.getQtyFrozen());
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run:
```bash
cd wms-server
mvn test -Dtest="com.wms.inventory.domain.model.InventoryTest" -pl .
```

Expected: FAIL — class `Inventory` (in new package) not found.

- [ ] **Step 3: Implement Inventory aggregate root**

Create `src/main/java/com/wms/inventory/domain/model/Inventory.java`:

```java
package com.wms.inventory.domain.model;

public class Inventory {

    private Long id;
    private Long warehouseId;
    private Long ownerId;
    private Long skuId;
    private Long locationId;
    private String batchNo;
    private StockStatus stockStatus;
    private Quantity qtyOnHand;
    private Quantity qtyAvailable;
    private Quantity qtyLocked;
    private Quantity qtyFrozen;
    private Integer version;

    private Inventory() {}

    public static Inventory create(Long warehouseId, Long ownerId, Long skuId,
                                   Long locationId, String batchNo, StockStatus stockStatus) {
        Inventory inv = new Inventory();
        inv.warehouseId = warehouseId;
        inv.ownerId = ownerId;
        inv.skuId = skuId;
        inv.locationId = locationId;
        inv.batchNo = batchNo;
        inv.stockStatus = stockStatus;
        inv.qtyOnHand = Quantity.ZERO;
        inv.qtyAvailable = Quantity.ZERO;
        inv.qtyLocked = Quantity.ZERO;
        inv.qtyFrozen = Quantity.ZERO;
        inv.version = 0;
        return inv;
    }

    public void addStock(Quantity qty) {
        this.qtyOnHand = this.qtyOnHand.add(qty);
        this.qtyAvailable = this.qtyAvailable.add(qty);
    }

    public InventoryLock lock(Quantity qty, String bizType, String bizNo) {
        if (this.qtyAvailable.lessThan(qty)) {
            throw new IllegalArgumentException(
                "Insufficient available stock: need " + qty.value() + ", have " + qtyAvailable.value());
        }
        this.qtyAvailable = this.qtyAvailable.subtract(qty);
        this.qtyLocked = this.qtyLocked.add(qty);
        return InventoryLock.create(this.id, qty, bizType, bizNo);
    }

    public void deductLocked(Quantity qty) {
        this.qtyOnHand = this.qtyOnHand.subtract(qty);
        this.qtyLocked = this.qtyLocked.subtract(qty);
    }

    public void releaseLock(Quantity qty) {
        this.qtyLocked = this.qtyLocked.subtract(qty);
        this.qtyAvailable = this.qtyAvailable.add(qty);
    }

    public void freeze(Quantity qty) {
        if (this.qtyAvailable.lessThan(qty)) {
            throw new IllegalArgumentException(
                "Insufficient available stock to freeze: need " + qty.value() + ", have " + qtyAvailable.value());
        }
        this.qtyAvailable = this.qtyAvailable.subtract(qty);
        this.qtyFrozen = this.qtyFrozen.add(qty);
    }

    public void unfreeze(Quantity qty) {
        this.qtyFrozen = this.qtyFrozen.subtract(qty);
        this.qtyAvailable = this.qtyAvailable.add(qty);
    }

    public void adjust(Quantity positiveQty) {
        this.qtyOnHand = this.qtyOnHand.add(positiveQty);
        this.qtyAvailable = this.qtyAvailable.add(positiveQty);
    }

    public void adjustNegative(Quantity qty) {
        this.qtyOnHand = this.qtyOnHand.subtract(qty);
        this.qtyAvailable = this.qtyAvailable.subtract(qty);
    }

    // Getters (no setters — state changes only through business methods)
    public Long getId() { return id; }
    public Long getWarehouseId() { return warehouseId; }
    public Long getOwnerId() { return ownerId; }
    public Long getSkuId() { return skuId; }
    public Long getLocationId() { return locationId; }
    public String getBatchNo() { return batchNo; }
    public StockStatus getStockStatus() { return stockStatus; }
    public Quantity getQtyOnHand() { return qtyOnHand; }
    public Quantity getQtyAvailable() { return qtyAvailable; }
    public Quantity getQtyLocked() { return qtyLocked; }
    public Quantity getQtyFrozen() { return qtyFrozen; }
    public Integer getVersion() { return version; }

    // Package-private: used only by repository for reconstitution
    void setId(Long id) { this.id = id; }
    void setVersion(Integer version) { this.version = version; }

    static Inventory reconstitute(Long id, Long warehouseId, Long ownerId, Long skuId,
                                  Long locationId, String batchNo, StockStatus stockStatus,
                                  Quantity qtyOnHand, Quantity qtyAvailable,
                                  Quantity qtyLocked, Quantity qtyFrozen, Integer version) {
        Inventory inv = new Inventory();
        inv.id = id;
        inv.warehouseId = warehouseId;
        inv.ownerId = ownerId;
        inv.skuId = skuId;
        inv.locationId = locationId;
        inv.batchNo = batchNo;
        inv.stockStatus = stockStatus;
        inv.qtyOnHand = qtyOnHand;
        inv.qtyAvailable = qtyAvailable;
        inv.qtyLocked = qtyLocked;
        inv.qtyFrozen = qtyFrozen;
        inv.version = version;
        return inv;
    }
}
```

- [ ] **Step 4: Implement InventoryLock entity**

Create `src/main/java/com/wms/inventory/domain/model/InventoryLock.java`:

```java
package com.wms.inventory.domain.model;

public class InventoryLock {

    private Long id;
    private Long inventoryId;
    private String bizType;
    private String bizNo;
    private Quantity lockedQty;
    private LockStatus status;

    private InventoryLock() {}

    static InventoryLock create(Long inventoryId, Quantity qty, String bizType, String bizNo) {
        InventoryLock lock = new InventoryLock();
        lock.inventoryId = inventoryId;
        lock.bizType = bizType;
        lock.bizNo = bizNo;
        lock.lockedQty = qty;
        lock.status = LockStatus.LOCKED;
        return lock;
    }

    public void consume() { this.status = LockStatus.CONSUMED; }
    public void release() { this.status = LockStatus.RELEASED; }

    public Long getId() { return id; }
    public Long getInventoryId() { return inventoryId; }
    public String getBizType() { return bizType; }
    public String getBizNo() { return bizNo; }
    public Quantity getLockedQty() { return lockedQty; }
    public LockStatus getStatus() { return status; }

    void setId(Long id) { this.id = id; }

    static InventoryLock reconstitute(Long id, Long inventoryId, String bizType, String bizNo,
                                      Quantity lockedQty, LockStatus status) {
        InventoryLock lock = new InventoryLock();
        lock.id = id;
        lock.inventoryId = inventoryId;
        lock.bizType = bizType;
        lock.bizNo = bizNo;
        lock.lockedQty = lockedQty;
        lock.status = status;
        return lock;
    }
}
```

- [ ] **Step 5: Implement InventoryTransaction entity**

Create `src/main/java/com/wms/inventory/domain/model/InventoryTransaction.java`:

```java
package com.wms.inventory.domain.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class InventoryTransaction {

    private Long id;
    private String bizType;
    private String bizNo;
    private Long warehouseId;
    private Long ownerId;
    private Long skuId;
    private Long locationId;
    private String batchNo;
    private BigDecimal changeQty;
    private BigDecimal beforeQty;
    private BigDecimal afterQty;
    private Long operatorId;
    private LocalDateTime operateTime;
    private String remark;

    private InventoryTransaction() {}

    public static InventoryTransaction record(Inventory inventory, String bizType, String bizNo,
                                              BigDecimal changeQty, BigDecimal beforeQty,
                                              BigDecimal afterQty, Long operatorId, String remark) {
        InventoryTransaction tx = new InventoryTransaction();
        tx.bizType = bizType;
        tx.bizNo = bizNo;
        tx.warehouseId = inventory.getWarehouseId();
        tx.ownerId = inventory.getOwnerId();
        tx.skuId = inventory.getSkuId();
        tx.locationId = inventory.getLocationId();
        tx.batchNo = inventory.getBatchNo();
        tx.changeQty = changeQty;
        tx.beforeQty = beforeQty;
        tx.afterQty = afterQty;
        tx.operatorId = operatorId;
        tx.operateTime = LocalDateTime.now();
        tx.remark = remark;
        return tx;
    }

    public Long getId() { return id; }
    public String getBizType() { return bizType; }
    public String getBizNo() { return bizNo; }
    public Long getWarehouseId() { return warehouseId; }
    public Long getOwnerId() { return ownerId; }
    public Long getSkuId() { return skuId; }
    public Long getLocationId() { return locationId; }
    public String getBatchNo() { return batchNo; }
    public BigDecimal getChangeQty() { return changeQty; }
    public BigDecimal getBeforeQty() { return beforeQty; }
    public BigDecimal getAfterQty() { return afterQty; }
    public Long getOperatorId() { return operatorId; }
    public LocalDateTime getOperateTime() { return operateTime; }
    public String getRemark() { return remark; }

    void setId(Long id) { this.id = id; }
}
```

- [ ] **Step 6: Run domain model tests**

Run:
```bash
cd wms-server
mvn test -Dtest="com.wms.inventory.domain.model.*" -pl .
```

Expected: All tests PASS.

- [ ] **Step 7: Commit**

```bash
cd wms-server
git add src/main/java/com/wms/inventory/domain/ src/test/java/com/wms/inventory/domain/
git commit -m "feat(inventory): add domain model — Inventory aggregate root + entities

Inventory is a rich aggregate root with business methods for lock/deduct/
release/freeze/unfreeze/adjust. InventoryLock and InventoryTransaction are
entities within the aggregate. All are pure Java with no framework deps.

Co-Authored-By: Claude Opus 4.6 (1M context) <noreply@anthropic.com>"
```

---

### Task 4: Create Repository Interface

**Files:**
- Create: `src/main/java/com/wms/inventory/domain/repository/InventoryRepository.java`

- [ ] **Step 1: Create InventoryRepository interface**

Create `src/main/java/com/wms/inventory/domain/repository/InventoryRepository.java`:

```java
package com.wms.inventory.domain.repository;

import com.wms.inventory.domain.model.Inventory;
import com.wms.inventory.domain.model.InventoryLock;
import com.wms.inventory.domain.model.InventoryTransaction;
import com.wms.inventory.domain.model.StockStatus;

import java.util.List;
import java.util.Optional;

public interface InventoryRepository {

    Optional<Inventory> findById(Long id);

    Optional<Inventory> findByUniqueKey(Long warehouseId, Long skuId, Long locationId,
                                        String batchNo, StockStatus stockStatus);

    List<Inventory> findAvailableByWarehouseAndSku(Long warehouseId, Long skuId);

    Inventory save(Inventory inventory);

    void saveLock(InventoryLock lock);

    Optional<InventoryLock> findActiveLock(Long inventoryId, String bizType, String bizNo);

    void updateLock(InventoryLock lock);

    void saveTransaction(InventoryTransaction transaction);

    InventoryPage findByCondition(InventoryQueryCondition condition, int page, int size);

    TransactionPage findTransactions(TransactionQueryCondition condition, int page, int size);
}
```

- [ ] **Step 2: Create query condition and page types**

Create `src/main/java/com/wms/inventory/domain/repository/InventoryQueryCondition.java`:

```java
package com.wms.inventory.domain.repository;

public record InventoryQueryCondition(
    Long warehouseId,
    Long skuId,
    Long locationId,
    String batchNo,
    String stockStatus
) {}
```

Create `src/main/java/com/wms/inventory/domain/repository/TransactionQueryCondition.java`:

```java
package com.wms.inventory.domain.repository;

public record TransactionQueryCondition(
    Long skuId,
    String bizType
) {}
```

Create `src/main/java/com/wms/inventory/domain/repository/InventoryPage.java`:

```java
package com.wms.inventory.domain.repository;

import com.wms.inventory.domain.model.Inventory;

import java.util.List;

public record InventoryPage(List<Inventory> records, long total) {}
```

Create `src/main/java/com/wms/inventory/domain/repository/TransactionPage.java`:

```java
package com.wms.inventory.domain.repository;

import com.wms.inventory.domain.model.InventoryTransaction;

import java.util.List;

public record TransactionPage(List<InventoryTransaction> records, long total) {}
```

- [ ] **Step 3: Commit**

```bash
cd wms-server
git add src/main/java/com/wms/inventory/domain/repository/
git commit -m "feat(inventory): add Repository interface for domain layer

Defines the persistence contract without framework dependencies.
Includes query condition records and page result types.

Co-Authored-By: Claude Opus 4.6 (1M context) <noreply@anthropic.com>"
```

---

### Task 5: Create Application Service DTOs

**Files:**
- Create: `src/main/java/com/wms/inventory/application/dto/AddStockCommand.java`
- Create: `src/main/java/com/wms/inventory/application/dto/LockStockCommand.java`
- Create: `src/main/java/com/wms/inventory/application/dto/DeductStockCommand.java`
- Create: `src/main/java/com/wms/inventory/application/dto/ReleaseStockCommand.java`
- Create: `src/main/java/com/wms/inventory/application/dto/FreezeStockCommand.java`
- Create: `src/main/java/com/wms/inventory/application/dto/UnfreezeStockCommand.java`
- Create: `src/main/java/com/wms/inventory/application/dto/AdjustStockCommand.java`
- Create: `src/main/java/com/wms/inventory/application/dto/InventoryView.java`
- Create: `src/main/java/com/wms/inventory/application/dto/InventoryTransactionView.java`

- [ ] **Step 1: Create all command records**

Create `src/main/java/com/wms/inventory/application/dto/AddStockCommand.java`:

```java
package com.wms.inventory.application.dto;

import java.math.BigDecimal;

public record AddStockCommand(
    Long warehouseId,
    Long ownerId,
    Long skuId,
    Long locationId,
    String batchNo,
    BigDecimal quantity,
    String bizType,
    String bizNo,
    Long operatorId
) {}
```

Create `src/main/java/com/wms/inventory/application/dto/LockStockCommand.java`:

```java
package com.wms.inventory.application.dto;

import java.math.BigDecimal;

public record LockStockCommand(
    Long inventoryId,
    BigDecimal quantity,
    String bizType,
    String bizNo
) {}
```

Create `src/main/java/com/wms/inventory/application/dto/DeductStockCommand.java`:

```java
package com.wms.inventory.application.dto;

import java.math.BigDecimal;

public record DeductStockCommand(
    Long inventoryId,
    BigDecimal quantity,
    String bizType,
    String bizNo
) {}
```

Create `src/main/java/com/wms/inventory/application/dto/ReleaseStockCommand.java`:

```java
package com.wms.inventory.application.dto;

import java.math.BigDecimal;

public record ReleaseStockCommand(
    Long inventoryId,
    BigDecimal quantity,
    String bizType,
    String bizNo
) {}
```

Create `src/main/java/com/wms/inventory/application/dto/FreezeStockCommand.java`:

```java
package com.wms.inventory.application.dto;

import java.math.BigDecimal;

public record FreezeStockCommand(
    Long inventoryId,
    BigDecimal quantity,
    String bizType,
    String remark
) {}
```

Create `src/main/java/com/wms/inventory/application/dto/UnfreezeStockCommand.java`:

```java
package com.wms.inventory.application.dto;

import java.math.BigDecimal;

public record UnfreezeStockCommand(
    Long inventoryId,
    BigDecimal quantity,
    String bizType,
    String remark
) {}
```

Create `src/main/java/com/wms/inventory/application/dto/AdjustStockCommand.java`:

```java
package com.wms.inventory.application.dto;

import java.math.BigDecimal;

public record AdjustStockCommand(
    Long inventoryId,
    BigDecimal adjustQty,
    String bizNo,
    Long operatorId
) {}
```

- [ ] **Step 2: Create view DTOs**

Create `src/main/java/com/wms/inventory/application/dto/InventoryView.java`:

```java
package com.wms.inventory.application.dto;

import com.wms.inventory.domain.model.Inventory;

import java.math.BigDecimal;

public record InventoryView(
    Long id,
    Long warehouseId,
    Long ownerId,
    Long skuId,
    Long locationId,
    String batchNo,
    String stockStatus,
    BigDecimal qtyOnHand,
    BigDecimal qtyAvailable,
    BigDecimal qtyLocked,
    BigDecimal qtyFrozen
) {
    public static InventoryView from(Inventory inv) {
        return new InventoryView(
            inv.getId(), inv.getWarehouseId(), inv.getOwnerId(),
            inv.getSkuId(), inv.getLocationId(), inv.getBatchNo(),
            inv.getStockStatus().name(),
            inv.getQtyOnHand().value(), inv.getQtyAvailable().value(),
            inv.getQtyLocked().value(), inv.getQtyFrozen().value()
        );
    }
}
```

Create `src/main/java/com/wms/inventory/application/dto/InventoryTransactionView.java`:

```java
package com.wms.inventory.application.dto;

import com.wms.inventory.domain.model.InventoryTransaction;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record InventoryTransactionView(
    Long id,
    String bizType,
    String bizNo,
    Long warehouseId,
    Long skuId,
    Long locationId,
    String batchNo,
    BigDecimal changeQty,
    BigDecimal beforeQty,
    BigDecimal afterQty,
    Long operatorId,
    LocalDateTime operateTime,
    String remark
) {
    public static InventoryTransactionView from(InventoryTransaction tx) {
        return new InventoryTransactionView(
            tx.getId(), tx.getBizType(), tx.getBizNo(),
            tx.getWarehouseId(), tx.getSkuId(), tx.getLocationId(),
            tx.getBatchNo(), tx.getChangeQty(), tx.getBeforeQty(),
            tx.getAfterQty(), tx.getOperatorId(), tx.getOperateTime(),
            tx.getRemark()
        );
    }
}
```

- [ ] **Step 3: Commit**

```bash
cd wms-server
git add src/main/java/com/wms/inventory/application/dto/
git commit -m "feat(inventory): add Application Service DTOs (commands + views)

Commands are immutable records for each use case.
Views convert domain objects to API-friendly representations.

Co-Authored-By: Claude Opus 4.6 (1M context) <noreply@anthropic.com>"
```

---

### Task 6: Create Application Service

**Files:**
- Create: `src/main/java/com/wms/inventory/application/InventoryApplicationService.java`
- Test: `src/test/java/com/wms/inventory/application/InventoryApplicationServiceTest.java`

- [ ] **Step 1: Write failing test for InventoryApplicationService**

Create `src/test/java/com/wms/inventory/application/InventoryApplicationServiceTest.java`:

```java
package com.wms.inventory.application;

import com.wms.inventory.application.dto.*;
import com.wms.inventory.domain.model.*;
import com.wms.inventory.domain.repository.InventoryRepository;
import com.wms.shared.exception.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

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

    // ======== addStock tests ========

    @Test
    void addStock_existing_inventory_updates_qty() {
        Inventory existing = Inventory.create(1L, 1L, 100L, 10L, "B001", StockStatus.QUALIFIED);
        existing.addStock(Quantity.of(80));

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

        ArgumentCaptor<Inventory> captor = ArgumentCaptor.forClass(Inventory.class);
        verify(inventoryRepository).save(captor.capture());
        assertEquals(Quantity.of(50), captor.getValue().getQtyOnHand());
    }

    // ======== lockStock tests ========

    @Test
    void lockStock_success() {
        Inventory inv = Inventory.create(1L, 1L, 100L, 10L, "B001", StockStatus.QUALIFIED);
        inv.addStock(Quantity.of(100));
        inv.setId(1L);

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
        Inventory inv = Inventory.create(1L, 1L, 100L, 10L, "B001", StockStatus.QUALIFIED);
        inv.addStock(Quantity.of(10));
        inv.setId(1L);

        when(inventoryRepository.findById(1L)).thenReturn(Optional.of(inv));

        BusinessException ex = assertThrows(BusinessException.class,
            () -> service.lockStock(new LockStockCommand(1L, new BigDecimal("100"), "OUT", "O1")));
        assertEquals(400, ex.getCode());
    }

    // ======== freezeStock tests ========

    @Test
    void freezeStock_success() {
        Inventory inv = Inventory.create(1L, 1L, 100L, 10L, "B001", StockStatus.QUALIFIED);
        inv.addStock(Quantity.of(100));
        inv.setId(1L);

        when(inventoryRepository.findById(1L)).thenReturn(Optional.of(inv));
        when(inventoryRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        service.freezeStock(new FreezeStockCommand(1L, new BigDecimal("20"), "FREEZE", "test"));

        assertEquals(Quantity.of(80), inv.getQtyAvailable());
        assertEquals(Quantity.of(20), inv.getQtyFrozen());
    }

    // ======== adjustStock tests ========

    @Test
    void adjustStock_positive() {
        Inventory inv = Inventory.create(1L, 1L, 100L, 10L, "B001", StockStatus.QUALIFIED);
        inv.addStock(Quantity.of(100));
        inv.setId(1L);

        when(inventoryRepository.findById(1L)).thenReturn(Optional.of(inv));
        when(inventoryRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        service.adjustStock(new AdjustStockCommand(1L, new BigDecimal("10"), "ST001", 1L));

        assertEquals(Quantity.of(110), inv.getQtyOnHand());
    }

    @Test
    void adjustStock_negative() {
        Inventory inv = Inventory.create(1L, 1L, 100L, 10L, "B001", StockStatus.QUALIFIED);
        inv.addStock(Quantity.of(100));
        inv.setId(1L);

        when(inventoryRepository.findById(1L)).thenReturn(Optional.of(inv));
        when(inventoryRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        service.adjustStock(new AdjustStockCommand(1L, new BigDecimal("-10"), "ST001", 1L));

        assertEquals(Quantity.of(90), inv.getQtyOnHand());
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run:
```bash
cd wms-server
mvn test -Dtest="com.wms.inventory.application.InventoryApplicationServiceTest" -pl .
```

Expected: FAIL — `InventoryApplicationService` not found.

- [ ] **Step 3: Implement InventoryApplicationService**

Create `src/main/java/com/wms/inventory/application/InventoryApplicationService.java`:

```java
package com.wms.inventory.application;

import com.wms.inventory.application.dto.*;
import com.wms.inventory.domain.model.*;
import com.wms.inventory.domain.repository.*;
import com.wms.shared.exception.BusinessException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@Transactional
public class InventoryApplicationService {

    private final InventoryRepository inventoryRepository;

    public InventoryApplicationService(InventoryRepository inventoryRepository) {
        this.inventoryRepository = inventoryRepository;
    }

    public void addStock(AddStockCommand cmd) {
        Inventory inventory = inventoryRepository
            .findByUniqueKey(cmd.warehouseId(), cmd.skuId(), cmd.locationId(), cmd.batchNo(), StockStatus.QUALIFIED)
            .orElseGet(() -> Inventory.create(cmd.warehouseId(), cmd.ownerId(), cmd.skuId(),
                cmd.locationId(), cmd.batchNo(), StockStatus.QUALIFIED));

        BigDecimal beforeQty = inventory.getQtyOnHand().value();
        inventory.addStock(Quantity.of(cmd.quantity()));
        inventoryRepository.save(inventory);

        inventoryRepository.saveTransaction(InventoryTransaction.record(
            inventory, cmd.bizType(), cmd.bizNo(),
            cmd.quantity(), beforeQty, inventory.getQtyOnHand().value(),
            cmd.operatorId(), null));
    }

    public void lockStock(LockStockCommand cmd) {
        Inventory inventory = getInventoryOrThrow(cmd.inventoryId());
        BigDecimal beforeQty = inventory.getQtyOnHand().value();

        try {
            InventoryLock lock = inventory.lock(Quantity.of(cmd.quantity()), cmd.bizType(), cmd.bizNo());
            inventoryRepository.save(inventory);
            inventoryRepository.saveLock(lock);

            inventoryRepository.saveTransaction(InventoryTransaction.record(
                inventory, cmd.bizType(), cmd.bizNo(),
                cmd.quantity().negate(), beforeQty, beforeQty, null, null));
        } catch (IllegalArgumentException e) {
            throw new BusinessException(400, e.getMessage());
        }
    }

    public void deductLockedStock(DeductStockCommand cmd) {
        Inventory inventory = getInventoryOrThrow(cmd.inventoryId());
        BigDecimal beforeQty = inventory.getQtyOnHand().value();

        inventory.deductLocked(Quantity.of(cmd.quantity()));
        inventoryRepository.save(inventory);

        inventoryRepository.findActiveLock(cmd.inventoryId(), cmd.bizType(), cmd.bizNo())
            .ifPresent(lock -> {
                lock.consume();
                inventoryRepository.updateLock(lock);
            });

        inventoryRepository.saveTransaction(InventoryTransaction.record(
            inventory, cmd.bizType(), cmd.bizNo(),
            cmd.quantity().negate(), beforeQty, inventory.getQtyOnHand().value(), null, null));
    }

    public void releaseLock(ReleaseStockCommand cmd) {
        Inventory inventory = getInventoryOrThrow(cmd.inventoryId());
        BigDecimal beforeQty = inventory.getQtyOnHand().value();

        inventory.releaseLock(Quantity.of(cmd.quantity()));
        inventoryRepository.save(inventory);

        inventoryRepository.findActiveLock(cmd.inventoryId(), cmd.bizType(), cmd.bizNo())
            .ifPresent(lock -> {
                lock.release();
                inventoryRepository.updateLock(lock);
            });

        inventoryRepository.saveTransaction(InventoryTransaction.record(
            inventory, cmd.bizType(), cmd.bizNo(),
            cmd.quantity(), beforeQty, beforeQty, null, null));
    }

    public void freezeStock(FreezeStockCommand cmd) {
        Inventory inventory = getInventoryOrThrow(cmd.inventoryId());
        BigDecimal beforeQty = inventory.getQtyOnHand().value();

        try {
            inventory.freeze(Quantity.of(cmd.quantity()));
            inventoryRepository.save(inventory);

            inventoryRepository.saveTransaction(InventoryTransaction.record(
                inventory, "FREEZE", cmd.bizType(),
                cmd.quantity().negate(), beforeQty, beforeQty, null, cmd.remark()));
        } catch (IllegalArgumentException e) {
            throw new BusinessException(400, e.getMessage());
        }
    }

    public void unfreezeStock(UnfreezeStockCommand cmd) {
        Inventory inventory = getInventoryOrThrow(cmd.inventoryId());
        BigDecimal beforeQty = inventory.getQtyOnHand().value();

        inventory.unfreeze(Quantity.of(cmd.quantity()));
        inventoryRepository.save(inventory);

        inventoryRepository.saveTransaction(InventoryTransaction.record(
            inventory, "UNFREEZE", cmd.bizType(),
            cmd.quantity(), beforeQty, beforeQty, null, cmd.remark()));
    }

    public void adjustStock(AdjustStockCommand cmd) {
        Inventory inventory = getInventoryOrThrow(cmd.inventoryId());
        BigDecimal beforeQty = inventory.getQtyOnHand().value();

        if (cmd.adjustQty().compareTo(BigDecimal.ZERO) >= 0) {
            inventory.adjust(Quantity.of(cmd.adjustQty()));
        } else {
            inventory.adjustNegative(Quantity.of(cmd.adjustQty().negate()));
        }
        inventoryRepository.save(inventory);

        inventoryRepository.saveTransaction(InventoryTransaction.record(
            inventory, "STOCKTAKE_ADJUST", cmd.bizNo(),
            cmd.adjustQty(), beforeQty, inventory.getQtyOnHand().value(),
            cmd.operatorId(), null));
    }

    // ======== Query methods (used by other contexts) ========

    @Transactional(readOnly = true)
    public List<InventoryView> findAvailableByWarehouseAndSku(Long warehouseId, Long skuId) {
        return inventoryRepository.findAvailableByWarehouseAndSku(warehouseId, skuId)
            .stream()
            .map(InventoryView::from)
            .toList();
    }

    @Transactional(readOnly = true)
    public InventoryView findById(Long id) {
        Inventory inv = getInventoryOrThrow(id);
        return InventoryView.from(inv);
    }

    @Transactional(readOnly = true)
    public PageResult<InventoryView> listInventory(Long warehouseId, Long skuId, Long locationId,
                                                    String batchNo, String stockStatus,
                                                    int page, int size) {
        InventoryQueryCondition condition = new InventoryQueryCondition(
            warehouseId, skuId, locationId, batchNo, stockStatus);
        InventoryPage result = inventoryRepository.findByCondition(condition, page, size);
        List<InventoryView> views = result.records().stream().map(InventoryView::from).toList();
        return new PageResult<>(views, result.total());
    }

    @Transactional(readOnly = true)
    public PageResult<InventoryTransactionView> listTransactions(Long skuId, String bizType,
                                                                  int page, int size) {
        TransactionQueryCondition condition = new TransactionQueryCondition(skuId, bizType);
        TransactionPage result = inventoryRepository.findTransactions(condition, page, size);
        List<InventoryTransactionView> views = result.records().stream()
            .map(InventoryTransactionView::from).toList();
        return new PageResult<>(views, result.total());
    }

    private Inventory getInventoryOrThrow(Long inventoryId) {
        return inventoryRepository.findById(inventoryId)
            .orElseThrow(() -> new BusinessException(404, "库存记录不存在"));
    }
}
```

- [ ] **Step 4: Create PageResult record**

Create `src/main/java/com/wms/inventory/application/PageResult.java`:

```java
package com.wms.inventory.application;

import java.util.List;

public record PageResult<T>(List<T> records, long total) {}
```

- [ ] **Step 5: Run application service tests**

Run:
```bash
cd wms-server
mvn test -Dtest="com.wms.inventory.application.InventoryApplicationServiceTest" -pl .
```

Expected: All tests PASS.

- [ ] **Step 6: Commit**

```bash
cd wms-server
git add src/main/java/com/wms/inventory/application/ src/test/java/com/wms/inventory/application/
git commit -m "feat(inventory): add Application Service with use case orchestration

Orchestrates domain operations, manages transactions, and exposes
query methods for cross-context consumers (outbound, stocktake).

Co-Authored-By: Claude Opus 4.6 (1M context) <noreply@anthropic.com>"
```

---

### Task 7: Create Infrastructure Layer (PO + Mapper + Repository Impl)

**Files:**
- Create: `src/main/java/com/wms/inventory/infrastructure/persistence/po/InventoryPO.java`
- Create: `src/main/java/com/wms/inventory/infrastructure/persistence/po/InventoryLockPO.java`
- Create: `src/main/java/com/wms/inventory/infrastructure/persistence/po/InventoryTransactionPO.java`
- Create: `src/main/java/com/wms/inventory/infrastructure/persistence/mapper/InventoryMapper.java`
- Create: `src/main/java/com/wms/inventory/infrastructure/persistence/mapper/InventoryLockMapper.java`
- Create: `src/main/java/com/wms/inventory/infrastructure/persistence/mapper/InventoryTransactionMapper.java`
- Create: `src/main/java/com/wms/inventory/infrastructure/persistence/InventoryRepositoryImpl.java`

- [ ] **Step 1: Create PO classes**

Create `src/main/java/com/wms/inventory/infrastructure/persistence/po/InventoryPO.java`:

```java
package com.wms.inventory.infrastructure.persistence.po;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("inventory")
public class InventoryPO {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long warehouseId;
    private Long ownerId;
    private Long skuId;
    private Long locationId;
    private String batchNo;
    private String serialNo;
    private String stockStatus;
    private BigDecimal qtyOnHand;
    private BigDecimal qtyAvailable;
    private BigDecimal qtyLocked;
    private BigDecimal qtyInTransit;
    @Version
    private Integer version;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
```

Create `src/main/java/com/wms/inventory/infrastructure/persistence/po/InventoryLockPO.java`:

```java
package com.wms.inventory.infrastructure.persistence.po;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("inventory_lock")
public class InventoryLockPO {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long inventoryId;
    private String bizType;
    private String bizNo;
    private BigDecimal lockedQty;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
```

Create `src/main/java/com/wms/inventory/infrastructure/persistence/po/InventoryTransactionPO.java`:

```java
package com.wms.inventory.infrastructure.persistence.po;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("inventory_transaction")
public class InventoryTransactionPO {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String bizType;
    private String bizNo;
    private Long warehouseId;
    private Long ownerId;
    private Long skuId;
    private Long locationId;
    private String batchNo;
    private String serialNo;
    private BigDecimal changeQty;
    private BigDecimal beforeQty;
    private BigDecimal afterQty;
    private Long operatorId;
    private LocalDateTime operateTime;
    private String remark;
    private LocalDateTime createdAt;
}
```

- [ ] **Step 2: Create Mapper interfaces**

Create `src/main/java/com/wms/inventory/infrastructure/persistence/mapper/InventoryMapper.java`:

```java
package com.wms.inventory.infrastructure.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.wms.inventory.infrastructure.persistence.po.InventoryPO;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface InventoryMapper extends BaseMapper<InventoryPO> {
}
```

Create `src/main/java/com/wms/inventory/infrastructure/persistence/mapper/InventoryLockMapper.java`:

```java
package com.wms.inventory.infrastructure.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.wms.inventory.infrastructure.persistence.po.InventoryLockPO;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface InventoryLockMapper extends BaseMapper<InventoryLockPO> {
}
```

Create `src/main/java/com/wms/inventory/infrastructure/persistence/mapper/InventoryTransactionMapper.java`:

```java
package com.wms.inventory.infrastructure.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.wms.inventory.infrastructure.persistence.po.InventoryTransactionPO;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface InventoryTransactionMapper extends BaseMapper<InventoryTransactionPO> {
}
```

- [ ] **Step 3: Implement InventoryRepositoryImpl**

Create `src/main/java/com/wms/inventory/infrastructure/persistence/InventoryRepositoryImpl.java`:

```java
package com.wms.inventory.infrastructure.persistence;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.wms.inventory.domain.model.*;
import com.wms.inventory.domain.repository.*;
import com.wms.inventory.infrastructure.persistence.mapper.*;
import com.wms.inventory.infrastructure.persistence.po.*;
import com.wms.shared.exception.BusinessException;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public class InventoryRepositoryImpl implements InventoryRepository {

    private final InventoryMapper inventoryMapper;
    private final InventoryLockMapper lockMapper;
    private final InventoryTransactionMapper transactionMapper;

    public InventoryRepositoryImpl(InventoryMapper inventoryMapper,
                                   InventoryLockMapper lockMapper,
                                   InventoryTransactionMapper transactionMapper) {
        this.inventoryMapper = inventoryMapper;
        this.lockMapper = lockMapper;
        this.transactionMapper = transactionMapper;
    }

    @Override
    public Optional<Inventory> findById(Long id) {
        InventoryPO po = inventoryMapper.selectById(id);
        return Optional.ofNullable(po).map(this::toDomain);
    }

    @Override
    public Optional<Inventory> findByUniqueKey(Long warehouseId, Long skuId, Long locationId,
                                                String batchNo, StockStatus stockStatus) {
        InventoryPO po = inventoryMapper.selectOne(
            new LambdaQueryWrapper<InventoryPO>()
                .eq(InventoryPO::getWarehouseId, warehouseId)
                .eq(InventoryPO::getSkuId, skuId)
                .eq(InventoryPO::getLocationId, locationId)
                .eq(InventoryPO::getBatchNo, batchNo)
                .eq(InventoryPO::getStockStatus, stockStatus.name()));
        return Optional.ofNullable(po).map(this::toDomain);
    }

    @Override
    public List<Inventory> findAvailableByWarehouseAndSku(Long warehouseId, Long skuId) {
        List<InventoryPO> list = inventoryMapper.selectList(
            new LambdaQueryWrapper<InventoryPO>()
                .eq(InventoryPO::getWarehouseId, warehouseId)
                .eq(InventoryPO::getSkuId, skuId)
                .gt(InventoryPO::getQtyAvailable, 0)
                .orderByAsc(InventoryPO::getCreatedAt));
        return list.stream().map(this::toDomain).toList();
    }

    @Override
    public Inventory save(Inventory inventory) {
        InventoryPO po = toPO(inventory);
        if (po.getId() == null) {
            po.setCreatedAt(LocalDateTime.now());
            po.setUpdatedAt(LocalDateTime.now());
            inventoryMapper.insert(po);
            inventory.setId(po.getId());
            inventory.setVersion(po.getVersion());
        } else {
            po.setUpdatedAt(LocalDateTime.now());
            int rows = inventoryMapper.updateById(po);
            if (rows == 0) {
                throw new BusinessException(409, "库存并发冲突，请重试");
            }
            inventory.setVersion(po.getVersion() + 1);
        }
        return inventory;
    }

    @Override
    public void saveLock(InventoryLock lock) {
        InventoryLockPO po = toLockPO(lock);
        po.setCreatedAt(LocalDateTime.now());
        po.setUpdatedAt(LocalDateTime.now());
        lockMapper.insert(po);
        lock.setId(po.getId());
    }

    @Override
    public Optional<InventoryLock> findActiveLock(Long inventoryId, String bizType, String bizNo) {
        InventoryLockPO po = lockMapper.selectOne(
            new LambdaQueryWrapper<InventoryLockPO>()
                .eq(InventoryLockPO::getInventoryId, inventoryId)
                .eq(InventoryLockPO::getBizType, bizType)
                .eq(InventoryLockPO::getBizNo, bizNo)
                .eq(InventoryLockPO::getStatus, LockStatus.LOCKED.name()));
        return Optional.ofNullable(po).map(this::toLockDomain);
    }

    @Override
    public void updateLock(InventoryLock lock) {
        InventoryLockPO po = toLockPO(lock);
        po.setUpdatedAt(LocalDateTime.now());
        lockMapper.updateById(po);
    }

    @Override
    public void saveTransaction(InventoryTransaction transaction) {
        InventoryTransactionPO po = toTransactionPO(transaction);
        po.setCreatedAt(LocalDateTime.now());
        transactionMapper.insert(po);
        transaction.setId(po.getId());
    }

    @Override
    public InventoryPage findByCondition(InventoryQueryCondition condition, int page, int size) {
        Page<InventoryPO> pageParam = new Page<>(page, size);
        LambdaQueryWrapper<InventoryPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(condition.warehouseId() != null, InventoryPO::getWarehouseId, condition.warehouseId())
            .eq(condition.skuId() != null, InventoryPO::getSkuId, condition.skuId())
            .eq(condition.locationId() != null, InventoryPO::getLocationId, condition.locationId())
            .eq(condition.batchNo() != null && !condition.batchNo().isEmpty(), InventoryPO::getBatchNo, condition.batchNo())
            .eq(condition.stockStatus() != null && !condition.stockStatus().isEmpty(), InventoryPO::getStockStatus, condition.stockStatus())
            .orderByDesc(InventoryPO::getUpdatedAt);

        Page<InventoryPO> result = inventoryMapper.selectPage(pageParam, wrapper);
        List<Inventory> records = result.getRecords().stream().map(this::toDomain).toList();
        return new InventoryPage(records, result.getTotal());
    }

    @Override
    public TransactionPage findTransactions(TransactionQueryCondition condition, int page, int size) {
        Page<InventoryTransactionPO> pageParam = new Page<>(page, size);
        LambdaQueryWrapper<InventoryTransactionPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(condition.skuId() != null, InventoryTransactionPO::getSkuId, condition.skuId())
            .eq(condition.bizType() != null, InventoryTransactionPO::getBizType, condition.bizType())
            .orderByDesc(InventoryTransactionPO::getCreatedAt);

        Page<InventoryTransactionPO> result = transactionMapper.selectPage(pageParam, wrapper);
        List<InventoryTransaction> records = result.getRecords().stream().map(this::toTransactionDomain).toList();
        return new TransactionPage(records, result.getTotal());
    }

    // ======== Mapping methods ========

    private Inventory toDomain(InventoryPO po) {
        return Inventory.reconstitute(
            po.getId(), po.getWarehouseId(), po.getOwnerId(), po.getSkuId(),
            po.getLocationId(), po.getBatchNo(),
            StockStatus.valueOf(po.getStockStatus()),
            Quantity.of(po.getQtyOnHand()), Quantity.of(po.getQtyAvailable()),
            Quantity.of(po.getQtyLocked()),
            Quantity.of(po.getQtyInTransit() != null ? po.getQtyInTransit() : java.math.BigDecimal.ZERO),
            po.getVersion());
    }

    private InventoryPO toPO(Inventory domain) {
        InventoryPO po = new InventoryPO();
        po.setId(domain.getId());
        po.setWarehouseId(domain.getWarehouseId());
        po.setOwnerId(domain.getOwnerId());
        po.setSkuId(domain.getSkuId());
        po.setLocationId(domain.getLocationId());
        po.setBatchNo(domain.getBatchNo());
        po.setStockStatus(domain.getStockStatus().name());
        po.setQtyOnHand(domain.getQtyOnHand().value());
        po.setQtyAvailable(domain.getQtyAvailable().value());
        po.setQtyLocked(domain.getQtyLocked().value());
        po.setQtyInTransit(domain.getQtyFrozen().value());
        po.setVersion(domain.getVersion());
        return po;
    }

    private InventoryLock toLockDomain(InventoryLockPO po) {
        return InventoryLock.reconstitute(
            po.getId(), po.getInventoryId(), po.getBizType(), po.getBizNo(),
            Quantity.of(po.getLockedQty()), LockStatus.valueOf(po.getStatus()));
    }

    private InventoryLockPO toLockPO(InventoryLock lock) {
        InventoryLockPO po = new InventoryLockPO();
        po.setId(lock.getId());
        po.setInventoryId(lock.getInventoryId());
        po.setBizType(lock.getBizType());
        po.setBizNo(lock.getBizNo());
        po.setLockedQty(lock.getLockedQty().value());
        po.setStatus(lock.getStatus().name());
        return po;
    }

    private InventoryTransaction toTransactionDomain(InventoryTransactionPO po) {
        InventoryTransaction tx = InventoryTransaction.record(
            Inventory.reconstitute(null, po.getWarehouseId(), po.getOwnerId(), po.getSkuId(),
                po.getLocationId(), po.getBatchNo(), StockStatus.QUALIFIED,
                Quantity.ZERO, Quantity.ZERO, Quantity.ZERO, Quantity.ZERO, 0),
            po.getBizType(), po.getBizNo(), po.getChangeQty(),
            po.getBeforeQty(), po.getAfterQty(), po.getOperatorId(), po.getRemark());
        tx.setId(po.getId());
        return tx;
    }

    private InventoryTransactionPO toTransactionPO(InventoryTransaction tx) {
        InventoryTransactionPO po = new InventoryTransactionPO();
        po.setId(tx.getId());
        po.setBizType(tx.getBizType());
        po.setBizNo(tx.getBizNo());
        po.setWarehouseId(tx.getWarehouseId());
        po.setOwnerId(tx.getOwnerId());
        po.setSkuId(tx.getSkuId());
        po.setLocationId(tx.getLocationId());
        po.setBatchNo(tx.getBatchNo());
        po.setChangeQty(tx.getChangeQty());
        po.setBeforeQty(tx.getBeforeQty());
        po.setAfterQty(tx.getAfterQty());
        po.setOperatorId(tx.getOperatorId());
        po.setOperateTime(tx.getOperateTime());
        po.setRemark(tx.getRemark());
        return po;
    }
}
```

- [ ] **Step 4: Commit**

```bash
cd wms-server
git add src/main/java/com/wms/inventory/infrastructure/
git commit -m "feat(inventory): add infrastructure layer — PO, Mapper, RepositoryImpl

Repository implementation converts between domain objects and POs.
Uses MyBatis-Plus for persistence with optimistic locking on save.

Co-Authored-By: Claude Opus 4.6 (1M context) <noreply@anthropic.com>"
```

---

### Task 8: Create new InventoryController (interfaces layer)

**Files:**
- Create: `src/main/java/com/wms/inventory/interfaces/rest/InventoryController.java`
- Create: `src/main/java/com/wms/inventory/interfaces/rest/dto/InventoryQueryParam.java`
- Create: `src/main/java/com/wms/inventory/interfaces/rest/dto/FreezeRequest.java`
- Create: `src/main/java/com/wms/inventory/interfaces/rest/dto/UnfreezeRequest.java`
- Create: `src/main/java/com/wms/inventory/interfaces/rest/dto/AdjustRequest.java`

- [ ] **Step 1: Create request DTOs**

Create `src/main/java/com/wms/inventory/interfaces/rest/dto/FreezeRequest.java`:

```java
package com.wms.inventory.interfaces.rest.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;

public record FreezeRequest(
    @NotNull Long inventoryId,
    @NotNull @Positive BigDecimal qty,
    String remark
) {}
```

Create `src/main/java/com/wms/inventory/interfaces/rest/dto/UnfreezeRequest.java`:

```java
package com.wms.inventory.interfaces.rest.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;

public record UnfreezeRequest(
    @NotNull Long inventoryId,
    @NotNull @Positive BigDecimal qty,
    String remark
) {}
```

Create `src/main/java/com/wms/inventory/interfaces/rest/dto/AdjustRequest.java`:

```java
package com.wms.inventory.interfaces.rest.dto;

import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record AdjustRequest(
    @NotNull Long inventoryId,
    @NotNull BigDecimal adjustQty,
    String remark
) {}
```

- [ ] **Step 2: Create new InventoryController**

Create `src/main/java/com/wms/inventory/interfaces/rest/InventoryController.java`:

```java
package com.wms.inventory.interfaces.rest;

import com.wms.inventory.application.InventoryApplicationService;
import com.wms.inventory.application.PageResult;
import com.wms.inventory.application.dto.*;
import com.wms.inventory.interfaces.rest.dto.*;
import com.wms.shared.result.R;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/inventory")
public class InventoryController {

    private final InventoryApplicationService appService;

    public InventoryController(InventoryApplicationService appService) {
        this.appService = appService;
    }

    @GetMapping
    public R<Map<String, Object>> list(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) Long warehouseId,
            @RequestParam(required = false) Long skuId,
            @RequestParam(required = false) Long locationId,
            @RequestParam(required = false) String batchNo,
            @RequestParam(required = false) String stockStatus) {

        PageResult<InventoryView> result = appService.listInventory(
            warehouseId, skuId, locationId, batchNo, stockStatus, page, size);
        return R.success(Map.of("records", result.records(), "total", result.total()));
    }

    @GetMapping("/transactions")
    public R<Map<String, Object>> transactions(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) Long skuId,
            @RequestParam(required = false) String bizType) {

        PageResult<InventoryTransactionView> result = appService.listTransactions(
            skuId, bizType, page, size);
        return R.success(Map.of("records", result.records(), "total", result.total()));
    }

    @PostMapping("/freeze")
    public R<Void> freeze(@Valid @RequestBody FreezeRequest request) {
        appService.freezeStock(new FreezeStockCommand(
            request.inventoryId(), request.qty(), "FREEZE", request.remark()));
        return R.success(null);
    }

    @PostMapping("/unfreeze")
    public R<Void> unfreeze(@Valid @RequestBody UnfreezeRequest request) {
        appService.unfreezeStock(new UnfreezeStockCommand(
            request.inventoryId(), request.qty(), "UNFREEZE", request.remark()));
        return R.success(null);
    }

    @PostMapping("/adjust")
    public R<Void> adjust(@Valid @RequestBody AdjustRequest request) {
        appService.adjustStock(new AdjustStockCommand(
            request.inventoryId(), request.adjustQty(), null, null));
        return R.success(null);
    }
}
```

- [ ] **Step 3: Commit**

```bash
cd wms-server
git add src/main/java/com/wms/inventory/interfaces/
git commit -m "feat(inventory): add REST controller (interfaces layer)

Uses typed request DTOs with @Valid instead of raw Map<String,Object>.
Delegates entirely to Application Service — no business logic.

Co-Authored-By: Claude Opus 4.6 (1M context) <noreply@anthropic.com>"
```

---

### Task 9: Wire up — Update MapperScan + delete old module + update callers

**Files:**
- Modify: `src/main/java/com/wms/WmsApplication.java`
- Delete: `src/main/java/com/wms/modules/inventory/` (entire directory)
- Modify: `src/main/java/com/wms/modules/inbound/service/InboundOrderServiceImpl.java`
- Modify: `src/main/java/com/wms/modules/outbound/service/OutboundOrderServiceImpl.java`
- Modify: `src/main/java/com/wms/modules/stocktake/service/StocktakeOrderServiceImpl.java`

- [ ] **Step 1: Update MapperScan to find new mapper packages**

In `src/main/java/com/wms/WmsApplication.java`, change:

```java
@MapperScan("com.wms.modules.**.mapper")
```

to:

```java
@MapperScan("com.wms.**.mapper")
```

This matches both old (`com.wms.modules.*.mapper`) and new (`com.wms.inventory.infrastructure.persistence.mapper`) locations.

- [ ] **Step 2: Delete old inventory module**

Run:
```bash
cd wms-server
rm -rf src/main/java/com/wms/modules/inventory
```

- [ ] **Step 3: Update InboundOrderServiceImpl**

Replace import:
```java
// Old
import com.wms.modules.inventory.service.InventoryService;

// New
import com.wms.inventory.application.InventoryApplicationService;
import com.wms.inventory.application.dto.AddStockCommand;
```

Replace field and usage:
```java
// Old
private final InventoryService inventoryService;
// ...
inventoryService.addStock(warehouseId, ownerId, skuId, locationId, batchNo, qty, "INBOUND", orderNo, operatorId);

// New
private final InventoryApplicationService inventoryAppService;
// ...
inventoryAppService.addStock(new AddStockCommand(warehouseId, ownerId, skuId, locationId, batchNo, qty, "INBOUND", orderNo, operatorId));
```

- [ ] **Step 4: Update OutboundOrderServiceImpl**

Remove:
```java
import com.wms.modules.inventory.model.entity.Inventory;
import com.wms.modules.inventory.mapper.InventoryMapper;
import com.wms.modules.inventory.service.InventoryService;
```

Add:
```java
import com.wms.inventory.application.InventoryApplicationService;
import com.wms.inventory.application.dto.*;
```

Replace field:
```java
// Old
private final InventoryService inventoryService;
private final InventoryMapper inventoryMapper;

// New
private final InventoryApplicationService inventoryAppService;
```

Replace allocation logic (which used `inventoryMapper` directly) to use `inventoryAppService.findAvailableByWarehouseAndSku(...)`.

Replace lock/deduct/release calls:
```java
// Old
inventoryService.lockStock(inventoryId, qty, "OUTBOUND", bizNo);
inventoryService.deductLockedStock(inventoryId, qty, "OUTBOUND", bizNo);
inventoryService.releaseLock(inventoryId, qty, "OUTBOUND", bizNo);

// New
inventoryAppService.lockStock(new LockStockCommand(inventoryId, qty, "OUTBOUND", bizNo));
inventoryAppService.deductLockedStock(new DeductStockCommand(inventoryId, qty, "OUTBOUND", bizNo));
inventoryAppService.releaseLock(new ReleaseStockCommand(inventoryId, qty, "OUTBOUND", bizNo));
```

- [ ] **Step 5: Update StocktakeOrderServiceImpl**

Remove:
```java
import com.wms.modules.inventory.mapper.InventoryMapper;
import com.wms.modules.inventory.model.entity.Inventory;
import com.wms.modules.inventory.service.InventoryService;
```

Add:
```java
import com.wms.inventory.application.InventoryApplicationService;
import com.wms.inventory.application.dto.*;
```

Replace field and calls similarly to outbound. Replace direct `inventoryMapper` queries with `inventoryAppService.findAvailableByWarehouseAndSku(...)` or `inventoryAppService.findById(...)`.

- [ ] **Step 6: Verify compilation**

Run:
```bash
cd wms-server
mvn compile -q
```

Expected: BUILD SUCCESS. Fix any remaining import/type issues.

- [ ] **Step 7: Commit**

```bash
cd wms-server
git add -A
git commit -m "refactor(inventory): wire DDD module, delete old, update callers

- MapperScan broadened to com.wms.**.mapper
- Old modules/inventory deleted
- Inbound, Outbound, Stocktake now use InventoryApplicationService
- Outbound/Stocktake no longer import InventoryMapper directly

Co-Authored-By: Claude Opus 4.6 (1M context) <noreply@anthropic.com>"
```

---

### Task 10: Update and verify tests

**Files:**
- Modify: `src/test/java/com/wms/modules/inventory/InventoryServiceTest.java` → move to new package
- Modify: `src/test/java/com/wms/modules/inventory/InventoryControllerTest.java` → move to new package
- Modify: Test imports in outbound/inbound/stocktake tests

- [ ] **Step 1: Move/rename InventoryServiceTest to test the new ApplicationService**

Delete old test file:
```bash
rm -rf src/test/java/com/wms/modules/inventory
```

The new `InventoryApplicationServiceTest` (created in Task 6) already covers the same scenarios. Verify it uses mocked repository.

- [ ] **Step 2: Create integration test for new controller**

Create `src/test/java/com/wms/inventory/interfaces/rest/InventoryControllerIntegrationTest.java`:

```java
package com.wms.inventory.interfaces.rest;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.wms.modules.auth.service.JwtService;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class InventoryControllerIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private JwtService jwtService;
    @Autowired private JdbcTemplate jdbcTemplate;

    private String token;

    @BeforeAll
    void seedInventory() {
        jdbcTemplate.execute(
            "INSERT INTO inventory (id, warehouse_id, owner_id, sku_id, location_id, batch_no, stock_status, " +
            "qty_on_hand, qty_available, qty_locked, qty_in_transit, version) " +
            "VALUES (8001, 1, 1, 1, 1, 'DDD-B001', 'QUALIFIED', 100, 80, 20, 0, 0)");
    }

    @BeforeEach
    void setUp() {
        token = jwtService.generateAccessToken(1L, "admin");
    }

    @Test
    void list_inventory_returns_seeded_data() throws Exception {
        MvcResult result = mockMvc.perform(get("/api/inventory")
                .header("Authorization", "Bearer " + token)
                .param("batchNo", "DDD-B001"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200))
            .andReturn();

        JsonNode data = objectMapper.readTree(result.getResponse().getContentAsString()).at("/data");
        Assertions.assertTrue(data.get("records").size() > 0);
        Assertions.assertEquals(100.0, data.get("records").get(0).get("qtyOnHand").asDouble());
    }

    @Test
    void freeze_then_verify_qty_changed() throws Exception {
        Map<String, Object> request = Map.of(
            "inventoryId", 8001,
            "qty", 10,
            "remark", "test freeze"
        );

        mockMvc.perform(post("/api/inventory/freeze")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));

        MvcResult result = mockMvc.perform(get("/api/inventory")
                .header("Authorization", "Bearer " + token)
                .param("batchNo", "DDD-B001"))
            .andReturn();

        JsonNode record = objectMapper.readTree(result.getResponse().getContentAsString())
            .at("/data/records/0");
        Assertions.assertEquals(70.0, record.get("qtyAvailable").asDouble());
    }

    @Test
    void list_transactions() throws Exception {
        mockMvc.perform(get("/api/inventory/transactions")
                .header("Authorization", "Bearer " + token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));
    }

    @Test
    void freeze_invalid_inventory_returns_404() throws Exception {
        Map<String, Object> request = Map.of("inventoryId", 99999, "qty", 10);

        mockMvc.perform(post("/api/inventory/freeze")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(404));
    }

    @Test
    void endpoints_require_auth() throws Exception {
        mockMvc.perform(get("/api/inventory"))
            .andExpect(status().isForbidden());
    }
}
```

- [ ] **Step 3: Run all tests**

Run:
```bash
cd wms-server
mvn test
```

Expected: All tests PASS. If any fail due to import changes in other test files, fix them.

- [ ] **Step 4: Fix any failing tests**

Common fixes needed:
- `src/test/java/com/wms/modules/outbound/OutboundOrderServiceTest.java` — update imports from old inventory to new
- `src/test/java/com/wms/modules/stocktake/StocktakeOrderServiceTest.java` — same
- `src/test/java/com/wms/modules/inbound/InboundOrderServiceTest.java` — same

- [ ] **Step 5: Final full test run**

Run:
```bash
cd wms-server
mvn test
```

Expected: BUILD SUCCESS — all tests pass.

- [ ] **Step 6: Commit**

```bash
cd wms-server
git add -A
git commit -m "test(inventory): migrate tests to DDD structure

- New InventoryControllerIntegrationTest replaces old InventoryControllerTest
- InventoryApplicationServiceTest covers domain + application logic
- Updated imports in inbound/outbound/stocktake tests

Co-Authored-By: Claude Opus 4.6 (1M context) <noreply@anthropic.com>"
```

---

## Verification Checklist

After completing all tasks:

- [ ] `mvn compile` succeeds with zero errors
- [ ] `mvn test` — all tests pass
- [ ] No file in `src/main/java/com/wms/common/` exists
- [ ] No file in `src/main/java/com/wms/modules/inventory/` exists
- [ ] `com.wms.inventory.domain.model.Inventory` has zero framework imports
- [ ] No module outside `com.wms.inventory` imports from `com.wms.inventory.infrastructure`
- [ ] API contract unchanged: `GET /api/inventory`, `GET /api/inventory/transactions`, `POST /api/inventory/freeze`, `POST /api/inventory/unfreeze`, `POST /api/inventory/adjust` all return same response shape

---

## Next Plans

After this plan is complete, subsequent plans follow the same pattern:

- **Phase 2**: `2026-05-XX-ddd-phase2-inbound.md` — InboundOrder aggregate + PutawayTask aggregate
- **Phase 3**: `2026-05-XX-ddd-phase3-outbound.md` — OutboundOrder aggregate + PickTask + FIFO DomainService
- **Phase 4**: `2026-05-XX-ddd-phase4-stocktake.md` — StocktakeOrder aggregate
- **Phase 5**: `2026-05-XX-ddd-phase5-master.md` — Master data validation + repository pattern
- **Phase 6**: `2026-05-XX-ddd-phase6-frontend.md` — Vue composables + Pinia lookup store
