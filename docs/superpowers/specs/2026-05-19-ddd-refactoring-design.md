# WMS DDD 架构重构设计文档

## 概述

将当前 Spring Boot 分层单体架构（贫血模型 + Service 层包含所有业务逻辑）改造为 DDD（领域驱动设计）架构。采用渐进式重构策略，保持 REST API 契约不变，逐模块迁移。

## 约束与决策

- **迁移策略**: 渐进式重构，每次改造一个 Bounded Context，持续可部署
- **跨 Context 通信**: 同步接口调用（通过 Application Service 接口）
- **CQRS**: 不引入，Repository 同时承载命令和查询
- **数据库**: 保持单库，表结构基本不变（仅增加必要的字段类型调整）
- **框架**: 保持 Spring Boot + MyBatis-Plus，不引入新框架

## Bounded Context 划分

| Bounded Context | 类型 | 职责 | 聚合根 |
|----------------|------|------|--------|
| **Inventory** | 核心域 | 库存数量管理、锁定/冻结/调整、库存查询 | `Inventory` |
| **Inbound** | 支撑域 | 入库单据生命周期、收货、上架任务 | `InboundOrder`, `PutawayTask` |
| **Outbound** | 支撑域 | 出库单据生命周期、库存分配、拣货、发货 | `OutboundOrder`, `PickTask` |
| **Stocktake** | 支撑域 | 盘点单据、差异审核、库存调整触发 | `StocktakeOrder` |
| **Master** | 通用域 | 仓库/库位/SKU/货主/供应商/客户 CRUD + 校验 | 各实体独立 |
| **Auth** | 通用域 | JWT 认证、权限校验、用户管理 | `User` |

## 目标包结构

```
com.wms
├── inventory/                          ← Bounded Context
│   ├── domain/
│   │   ├── model/
│   │   │   ├── Inventory.java          ← Aggregate Root
│   │   │   ├── InventoryLock.java      ← Entity
│   │   │   ├── InventoryTransaction.java ← Entity
│   │   │   ├── Quantity.java           ← Value Object
│   │   │   └── InventoryStatus.java    ← Value Object (enum)
│   │   ├── repository/
│   │   │   └── InventoryRepository.java ← Repository 接口
│   │   └── service/
│   │       └── InventoryDomainService.java ← 域服务（FIFO 分配等跨聚合逻辑）
│   ├── application/
│   │   ├── InventoryApplicationService.java ← 用例编排 + 事务
│   │   └── dto/
│   │       ├── AddStockCommand.java
│   │       ├── LockStockCommand.java
│   │       ├── DeductStockCommand.java
│   │       ├── AdjustStockCommand.java
│   │       └── InventoryView.java       ← 查询返回 DTO
│   ├── infrastructure/
│   │   └── persistence/
│   │       ├── InventoryRepositoryImpl.java ← Repository 实现
│   │       ├── InventoryMapper.java         ← MyBatis-Plus Mapper
│   │       ├── InventoryLockMapper.java
│   │       ├── InventoryTransactionMapper.java
│   │       └── po/
│   │           ├── InventoryPO.java         ← 持久化对象
│   │           ├── InventoryLockPO.java
│   │           └── InventoryTransactionPO.java
│   └── interfaces/
│       └── rest/
│           └── InventoryController.java
│
├── inbound/
│   ├── domain/
│   │   ├── model/
│   │   │   ├── InboundOrder.java        ← Aggregate Root
│   │   │   ├── InboundOrderItem.java    ← Entity（属于 InboundOrder 聚合）
│   │   │   ├── ReceiveRecord.java       ← Entity
│   │   │   ├── PutawayTask.java         ← 独立 Aggregate Root
│   │   │   ├── InboundOrderStatus.java  ← Value Object (enum)
│   │   │   ├── PutawayTaskStatus.java   ← Value Object (enum)
│   │   │   └── OrderNumber.java         ← Value Object
│   │   ├── repository/
│   │   │   ├── InboundOrderRepository.java
│   │   │   └── PutawayTaskRepository.java
│   │   └── service/
│   │       └── InboundDomainService.java ← 收货→上架编排
│   ├── application/
│   │   ├── InboundApplicationService.java
│   │   └── dto/
│   ├── infrastructure/
│   │   └── persistence/
│   └── interfaces/
│       └── rest/
│           ├── InboundOrderController.java
│           └── PutawayTaskController.java
│
├── outbound/
│   ├── domain/
│   │   ├── model/
│   │   │   ├── OutboundOrder.java       ← Aggregate Root
│   │   │   ├── OutboundOrderItem.java   ← Entity
│   │   │   ├── PickTask.java            ← 独立 Aggregate Root
│   │   │   ├── OutboundOrderStatus.java ← Value Object (enum)
│   │   │   ├── PickTaskStatus.java      ← Value Object (enum)
│   │   │   └── AllocationResult.java    ← Value Object
│   │   ├── repository/
│   │   │   ├── OutboundOrderRepository.java
│   │   │   └── PickTaskRepository.java
│   │   └── service/
│   │       └── OutboundDomainService.java ← 分配策略
│   ├── application/
│   │   ├── OutboundApplicationService.java
│   │   └── dto/
│   ├── infrastructure/
│   │   └── persistence/
│   └── interfaces/
│       └── rest/
│
├── stocktake/
│   ├── domain/
│   │   ├── model/
│   │   │   ├── StocktakeOrder.java      ← Aggregate Root
│   │   │   ├── StocktakeOrderItem.java  ← Entity
│   │   │   ├── StocktakeStatus.java     ← Value Object (enum)
│   │   │   └── StocktakeMethod.java     ← Value Object (enum)
│   │   ├── repository/
│   │   └── service/
│   ├── application/
│   ├── infrastructure/
│   └── interfaces/
│
├── master/
│   ├── domain/
│   │   ├── model/
│   │   │   ├── Warehouse.java
│   │   │   ├── WarehouseZone.java
│   │   │   ├── WarehouseLocation.java
│   │   │   ├── Sku.java
│   │   │   ├── Owner.java
│   │   │   ├── Supplier.java
│   │   │   ├── Customer.java
│   │   │   ├── LocationCode.java        ← Value Object
│   │   │   └── SkuCode.java             ← Value Object
│   │   └── repository/
│   │       ├── WarehouseRepository.java
│   │       ├── SkuRepository.java
│   │       └── ... (每个实体一个)
│   ├── application/
│   │   ├── MasterDataApplicationService.java
│   │   └── dto/
│   ├── infrastructure/
│   │   └── persistence/
│   └── interfaces/
│       └── rest/
│           └── MasterDataController.java
│
├── auth/
│   ├── domain/
│   ├── application/
│   ├── infrastructure/
│   └── interfaces/
│
└── shared/
    ├── domain/
    │   ├── BaseEntity.java              ← id + createdAt + updatedAt + deleted
    │   ├── AggregateRoot.java           ← extends BaseEntity
    │   └── ValueObject.java             ← marker interface
    ├── exception/
    │   ├── BusinessException.java
    │   └── GlobalExceptionHandler.java
    ├── result/
    │   └── R.java
    └── infrastructure/
        ├── OrderNumberGenerator.java    ← 订单号生成接口
        └── DefaultOrderNumberGenerator.java ← Clock 注入的实现
```

## 核心设计模式

### 1. 聚合根（Aggregate Root）— 富领域模型

聚合根封装所有业务不变量，外部不能直接修改内部状态。

```java
public class Inventory extends AggregateRoot {
    private Long warehouseId;
    private Long skuId;
    private Long locationId;
    private String batchNo;
    private Quantity qtyOnHand;
    private Quantity qtyAvailable;
    private Quantity qtyLocked;
    private Quantity qtyFrozen;
    private InventoryStatus status;
    private Integer version; // 乐观锁

    public InventoryLock lock(Quantity qty, String reason) {
        if (this.qtyAvailable.lessThan(qty)) {
            throw new BusinessException(400, "可用库存不足");
        }
        this.qtyAvailable = this.qtyAvailable.subtract(qty);
        this.qtyLocked = this.qtyLocked.add(qty);
        return new InventoryLock(this.id, qty, reason);
    }

    public void deductLocked(Quantity qty) {
        this.qtyLocked = this.qtyLocked.subtract(qty);
        this.qtyOnHand = this.qtyOnHand.subtract(qty);
    }

    public void releaseLock(Quantity qty) {
        this.qtyLocked = this.qtyLocked.subtract(qty);
        this.qtyAvailable = this.qtyAvailable.add(qty);
    }

    public void addStock(Quantity qty) {
        this.qtyOnHand = this.qtyOnHand.add(qty);
        this.qtyAvailable = this.qtyAvailable.add(qty);
    }

    public void freeze(Quantity qty) {
        if (this.qtyAvailable.lessThan(qty)) {
            throw new BusinessException(400, "可用库存不足以冻结");
        }
        this.qtyAvailable = this.qtyAvailable.subtract(qty);
        this.qtyFrozen = this.qtyFrozen.add(qty);
    }

    public void unfreeze(Quantity qty) {
        this.qtyFrozen = this.qtyFrozen.subtract(qty);
        this.qtyAvailable = this.qtyAvailable.add(qty);
    }

    public void adjust(Quantity newQtyOnHand) {
        Quantity diff = newQtyOnHand.subtract(this.qtyOnHand);
        this.qtyOnHand = newQtyOnHand;
        this.qtyAvailable = this.qtyAvailable.add(diff);
    }
}
```

```java
public class InboundOrder extends AggregateRoot {
    private OrderNumber orderNo;
    private InboundOrderStatus status;
    private List<InboundOrderItem> items;
    private List<ReceiveRecord> receiveRecords;

    public ReceiveRecord receive(Long skuId, Quantity qty) {
        InboundOrderItem item = findItem(skuId);
        item.receive(qty);
        updateStatusAfterReceive();
        return new ReceiveRecord(this.id, skuId, qty);
    }

    public void complete() {
        if (!this.status.canTransitionTo(InboundOrderStatus.COMPLETED)) {
            throw new BusinessException(400, "当前状态不允许完成");
        }
        this.status = InboundOrderStatus.COMPLETED;
    }

    private void updateStatusAfterReceive() {
        boolean allReceived = items.stream().allMatch(InboundOrderItem::isFullyReceived);
        this.status = allReceived ? InboundOrderStatus.RECEIVED : InboundOrderStatus.PARTIAL_RECEIVED;
    }
}
```

### 2. Value Object — 类型安全 + 不变量保护

```java
public record Quantity(BigDecimal value) implements ValueObject {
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

    public static final Quantity ZERO = new Quantity(BigDecimal.ZERO);

    public boolean lessThan(Quantity other) {
        return this.value.compareTo(other.value) < 0;
    }

    public Quantity add(Quantity other) {
        return new Quantity(this.value.add(other.value));
    }

    public Quantity subtract(Quantity other) {
        BigDecimal result = this.value.subtract(other.value);
        if (result.compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessException(400, "数量不能为负");
        }
        return new Quantity(result);
    }
}
```

```java
public record OrderNumber(String value) implements ValueObject {
    public OrderNumber {
        Objects.requireNonNull(value);
        if (!value.matches("[A-Z]{2}\\d{14,18}")) {
            throw new IllegalArgumentException("Invalid order number format: " + value);
        }
    }
}
```

### 3. 状态枚举 + 转换守卫

```java
public enum InboundOrderStatus {
    NEW, PARTIAL_RECEIVED, RECEIVED, COMPLETED, CANCELLED;

    public boolean canTransitionTo(InboundOrderStatus target) {
        return switch (this) {
            case NEW -> target == PARTIAL_RECEIVED || target == RECEIVED || target == CANCELLED;
            case PARTIAL_RECEIVED -> target == RECEIVED || target == CANCELLED;
            case RECEIVED -> target == COMPLETED;
            case COMPLETED, CANCELLED -> false;
        };
    }

    public void assertCanTransitionTo(InboundOrderStatus target) {
        if (!canTransitionTo(target)) {
            throw new BusinessException(400,
                String.format("状态 %s 不能转换为 %s", this, target));
        }
    }
}
```

### 4. Repository 模式（依赖倒置）

域层定义接口：

```java
// inventory/domain/repository/InventoryRepository.java
public interface InventoryRepository {
    Optional<Inventory> findById(Long id);
    Optional<Inventory> findByWarehouseAndSkuAndLocation(Long warehouseId, Long skuId, Long locationId, String batchNo);
    List<Inventory> findAvailableByWarehouseAndSku(Long warehouseId, Long skuId);
    Inventory save(Inventory inventory);
    Page<Inventory> findByCondition(InventoryQuery query, int page, int size);
}
```

infrastructure 层实现：

```java
// inventory/infrastructure/persistence/InventoryRepositoryImpl.java
@Repository
public class InventoryRepositoryImpl implements InventoryRepository {
    private final InventoryMapper mapper;

    @Override
    public Optional<Inventory> findById(Long id) {
        InventoryPO po = mapper.selectById(id);
        return Optional.ofNullable(po).map(this::toDomain);
    }

    @Override
    public Inventory save(Inventory inventory) {
        InventoryPO po = toPO(inventory);
        if (po.getId() == null) {
            mapper.insert(po);
        } else {
            int rows = mapper.updateById(po); // 乐观锁
            if (rows == 0) {
                throw new BusinessException(409, "库存已被其他操作修改，请重试");
            }
        }
        return toDomain(po);
    }

    private Inventory toDomain(InventoryPO po) { /* PO → Domain Object 转换 */ }
    private InventoryPO toPO(Inventory domain) { /* Domain Object → PO 转换 */ }
}
```

### 5. Application Service — 用例编排

```java
// inventory/application/InventoryApplicationService.java
@Service
@Transactional
public class InventoryApplicationService {
    private final InventoryRepository inventoryRepository;
    private final InventoryDomainService domainService;

    public void addStock(AddStockCommand cmd) {
        Inventory inventory = inventoryRepository
            .findByWarehouseAndSkuAndLocation(cmd.warehouseId(), cmd.skuId(), cmd.locationId(), cmd.batchNo())
            .orElseGet(() -> Inventory.create(cmd.warehouseId(), cmd.skuId(), cmd.locationId(), cmd.batchNo()));

        inventory.addStock(Quantity.of(cmd.quantity()));
        inventoryRepository.save(inventory);
    }

    public Long lockStock(LockStockCommand cmd) {
        Inventory inventory = inventoryRepository.findById(cmd.inventoryId())
            .orElseThrow(() -> new BusinessException(404, "库存记录不存在"));

        InventoryLock lock = inventory.lock(Quantity.of(cmd.quantity()), cmd.reason());
        inventoryRepository.save(inventory);
        return lock.getId();
    }

    public List<InventoryView> findAvailable(Long warehouseId, Long skuId) {
        return inventoryRepository.findAvailableByWarehouseAndSku(warehouseId, skuId)
            .stream()
            .map(InventoryView::from)
            .toList();
    }
}
```

### 6. 跨 Context 依赖

Outbound 依赖 Inventory 的 Application Service：

```java
// outbound/application/OutboundApplicationService.java
@Service
@Transactional
public class OutboundApplicationService {
    private final OutboundOrderRepository orderRepository;
    private final InventoryApplicationService inventoryAppService; // 跨 context 调用
    private final OutboundDomainService domainService;

    public void allocate(Long orderId) {
        OutboundOrder order = orderRepository.findById(orderId)
            .orElseThrow(() -> new BusinessException(404, "出库单不存在"));

        for (OutboundOrderItem item : order.getItems()) {
            List<InventoryView> available = inventoryAppService
                .findAvailable(order.getWarehouseId(), item.getSkuId());

            List<AllocationResult> results = domainService.allocateFifo(item, available);

            for (AllocationResult result : results) {
                inventoryAppService.lockStock(new LockStockCommand(
                    result.inventoryId(), result.quantity(), "出库分配:" + order.getOrderNo()
                ));
            }
            order.recordAllocation(item.getSkuId(), results);
        }

        orderRepository.save(order);
    }
}
```

### 7. Controller — 纯 HTTP 映射

```java
// inventory/interfaces/rest/InventoryController.java
@RestController
@RequestMapping("/api/inventories")
public class InventoryController {
    private final InventoryApplicationService appService;

    @GetMapping
    public R<Page<InventoryView>> list(InventoryQueryParam param) {
        return R.ok(appService.query(param.toQuery(), param.getPage(), param.getSize()));
    }

    @PostMapping("/{id}/lock")
    public R<Void> lock(@PathVariable Long id, @Valid @RequestBody LockStockCommand cmd) {
        appService.lockStock(cmd.withInventoryId(id));
        return R.ok();
    }

    @PostMapping("/{id}/freeze")
    public R<Void> freeze(@PathVariable Long id, @Valid @RequestBody FreezeCommand cmd) {
        appService.freeze(cmd.withInventoryId(id));
        return R.ok();
    }
}
```

## 层间依赖规则

```
interfaces (REST) → application → domain ← infrastructure (persistence)
```

- **domain 层**: 零框架依赖。纯 Java POJO + 接口。不使用 `@Data`/`@TableName`/`@Autowired` 等注解。
- **application 层**: Spring `@Service` + `@Transactional`。依赖 domain 层的 Repository 接口和 Domain Service。负责 DTO ↔ Domain Object 转换。
- **infrastructure 层**: 实现 domain 定义的 Repository。使用 MyBatis-Plus `@Mapper`。管理 PO（Persistence Object）与 Domain Object 的映射。
- **interfaces 层**: Spring `@RestController`。参数校验（`@Valid`）。调用 Application Service。不包含任何业务逻辑。
- **shared**: 跨 context 共享的基础类型（BaseEntity, R, BusinessException）。

## 迁移顺序

| Phase | 范围 | 关键产出 | 验证标准 |
|-------|------|----------|----------|
| 0 | 清理 common/shared 冲突 | 统一到 shared 包，删除 common | 应用正常启动，无 bean 冲突 |
| 1 | Inventory DDD 化 | Aggregate Root + Repository + Application Service | 现有 InventoryControllerTest 通过，API 不变 |
| 2 | Inbound DDD 化 | InboundOrder 聚合 + 状态 enum + OrderNumberGenerator | InboundOrderControllerTest 通过 |
| 3 | Outbound DDD 化 | OutboundOrder 聚合 + FIFO 分配内聚到 DomainService | OutboundOrderControllerTest 通过 |
| 4 | Stocktake DDD 化 | StocktakeOrder 聚合 + 跨 context 调用 InventoryAppService | StocktakeControllerTest 通过 |
| 5 | Master 重构 | 加入唯一性校验 + 引用完整性检查 | MasterDataControllerTest 通过 |
| 6 | 前端 composable 重构 | useCrudPage + useLookupStore + TypeScript interfaces | 前端功能不变，npm run type-check 通过 |

每个 Phase 结束时：
1. 所有现有测试通过（`mvn test`）
2. REST API 契约不变（请求/响应格式不变）
3. 可独立部署

## 前端配套变更（Phase 6）

后端 DDD 化不改变 REST API，前端独立重构：

### 抽取 composable
- `usePaginatedList(fetchFn)`: 管理 loading/tableData/total/queryParams/fetchData/handleSearch/handleReset
- `useDialogForm(config)`: 管理 dialogVisible/isEdit/formData/handleAdd/handleEdit/handleSubmit
- `useCrudPage(api, config)`: 组合以上两者，提供完整 CRUD 页面逻辑

### 建立 lookup store
- `useLookupStore` (Pinia): 统一 fetch + cache 仓库/SKU/供应商等引用数据
- TTL 失效策略，避免重复网络请求

### API 层类型化
- `createCrudApi<T>(basePath)` 工厂函数
- TypeScript interface 定义请求/响应类型

### 消除重复
- 共享 status map 模块（每个业务域的状态/标签映射）
- 共享页面级 CSS（或 utility class）
