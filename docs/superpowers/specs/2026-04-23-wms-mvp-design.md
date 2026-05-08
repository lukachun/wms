# WMS 仓储管理系统 MVP 设计规格

## 概述

基于 `wms-design-plan.md` 的完整方案，本文档定义 MVP 第一阶段的技术设计规格，覆盖从项目结构到数据库模型、核心业务流程、接口设计、前端页面、安全与库存事务的完整技术蓝图。

### MVP 范围

- 用户/角色/权限（RBAC）
- 仓库/库区/库位/SKU/货主/供应商/客户管理
- 入库管理（收货 + 上架）
- 出库管理（分配 + 拣货 + 发运）
- 库存管理（查询 + 流水 + 冻结/解冻）
- 盘点管理
- PDA H5 基础扫码作业（收货/上架/拣货/盘点）

### 不在 MVP 范围

- 波次管理、补货策略
- 临期管理、库龄分析
- 绩效报表、预警中心
- 外部系统集成（ERP/OMS/TMS）
- 智能推荐、AI 预测
- 多组织/多货主复杂结算

---

## 1. 技术栈

| 层面 | 技术 | 版本 |
|------|------|------|
| 后端框架 | Spring Boot | 3.2+ |
| ORM | MyBatis-Plus | 3.5+ |
| 安全 | Spring Security + JWT | - |
| 缓存 | Redis + Redisson | - |
| 数据库 | MySQL | 8.0+ |
| 构建 | Maven | - |
| 前端框架 | Vue 3 + TypeScript | - |
| UI 组件 | Element Plus | - |
| 状态管理 | Pinia | - |
| HTTP 客户端 | Axios | - |
| 构建工具 | Vite | - |
| 对象转换 | MapStruct | - |

---

## 2. 项目结构

```
wms/
├── wms-server/                          # Spring Boot 后端
│   ├── pom.xml
│   └── src/main/java/com/wms/
│       ├── WmsApplication.java
│       ├── common/                      # 通用工具
│       │   ├── result/                  # 统一响应 R<T>
│       │   ├── exception/               # 全局异常处理
│       │   ├── enums/                   # 全局枚举
│       │   └── util/                    # 工具类
│       ├── config/                      # 配置
│       │   ├── SecurityConfig.java
│       │   ├── RedisConfig.java
│       │   ├── MybatisPlusConfig.java
│       │   └── CorsConfig.java
│       ├── modules/                     # 业务模块
│       │   ├── auth/                    # 认证鉴权
│       │   ├── system/                  # 用户/角色/权限/菜单
│       │   ├── master/                  # 基础资料
│       │   ├── inbound/                 # 入库管理
│       │   ├── outbound/               # 出库管理
│       │   ├── inventory/              # 库存管理
│       │   └── stocktake/              # 盘点管理
│       └── resources/
│           ├── application.yml
│           ├── application-dev.yml
│           └── mapper/                  # MyBatis XML
├── wms-web/                             # Vue 3 前端
│   ├── package.json
│   └── src/
│       ├── api/                         # API 请求封装
│       ├── views/                       # 页面
│       ├── components/                  # 公共组件
│       ├── router/                      # 路由（动态菜单）
│       ├── stores/                      # Pinia 状态管理
│       ├── utils/                       # 工具
│       └── layouts/                     # 布局
├── docs/                                # 设计文档
└── sql/                                 # 数据库脚本
```

每个业务模块内部统一分层：

```
modules/<module>/
├── controller/     # REST 接口
├── service/        # 业务逻辑接口 + 实现
├── mapper/         # MyBatis-Plus Mapper
├── model/
│   ├── entity/     # 数据库实体
│   ├── dto/        # 请求参数
│   ├── vo/         # 响应视图
│   └── enums/      # 模块枚举
└── convert/        # MapStruct 转换器
```

---

## 3. 数据库模型

所有表统一包含 `id`(bigint 主键自增)、`created_at`(datetime)、`updated_at`(datetime)、`deleted`(tinyint 逻辑删除)。

### 3.1 系统模块

```sql
-- 用户表
sys_user (
  id, username, password, real_name, phone, email,
  status, warehouse_id,
  created_at, updated_at, deleted
)

-- 角色表
sys_role (
  id, role_code, role_name, status, remark,
  created_at, updated_at, deleted
)

-- 用户角色关联
sys_user_role (id, user_id, role_id)

-- 菜单/权限表
sys_menu (
  id, parent_id, menu_name, menu_type, path, component,
  permission, icon, sort, status,
  created_at, updated_at, deleted
)

-- 角色菜单关联
sys_role_menu (id, role_id, menu_id)

-- 操作日志
sys_operation_log (
  id, module, operation, method, params, result,
  operator_id, operator_name, ip, operate_time
)
```

### 3.2 基础资料

```sql
-- 仓库
warehouse (
  id, warehouse_code, warehouse_name, warehouse_type,
  address, contact, phone, status, remark,
  created_at, updated_at, deleted
)

-- 库区
warehouse_zone (
  id, warehouse_id, zone_code, zone_name, zone_type,
  temperature_layer, status, remark,
  created_at, updated_at, deleted
)

-- 库位
warehouse_location (
  id, warehouse_id, zone_id, location_code, location_type,
  capacity_qty, capacity_volume, capacity_weight,
  is_mix_sku_allowed, is_mix_batch_allowed, status,
  created_at, updated_at, deleted
)

-- 货主
owner (
  id, owner_code, owner_name, contact, phone, address, status,
  created_at, updated_at, deleted
)

-- 供应商
supplier (
  id, supplier_code, supplier_name, contact, phone, address, status,
  created_at, updated_at, deleted
)

-- 客户
customer (
  id, customer_code, customer_name, contact, phone, address, status,
  created_at, updated_at, deleted
)

-- 商品 SKU
sku (
  id, sku_code, sku_name, category, spec, unit,
  weight, volume, shelf_life_days,
  batch_rule, serial_rule, barcode, status,
  created_at, updated_at, deleted
)
```

### 3.3 入库单据

```sql
-- 入库单
inbound_order (
  id, order_no, biz_type, warehouse_id, owner_id, supplier_id,
  expected_arrival_date, status, remark,
  created_by, created_at, updated_at, deleted
)
-- biz_type: PURCHASE / PRODUCTION / RETURN / TRANSFER / OTHER
-- status: NEW / PARTIAL_RECEIVED / RECEIVED / PENDING_PUTAWAY / PARTIAL_PUTAWAY / COMPLETED / CANCELLED

-- 入库单明细
inbound_order_item (
  id, order_id, sku_id,
  expected_qty, received_qty, putaway_qty,
  batch_no, production_date, expiry_date, status,
  created_at, updated_at
)

-- 收货记录
receive_record (
  id, order_id, order_item_id, sku_id, qty,
  batch_no, serial_no, production_date, expiry_date,
  operator_id, receive_time,
  created_at
)

-- 上架任务
putaway_task (
  id, order_id, order_item_id, sku_id, qty,
  from_location_id, to_location_id, batch_no,
  status, operator_id, completed_at,
  created_at, updated_at
)
-- status: PENDING / IN_PROGRESS / COMPLETED / CANCELLED
```

### 3.4 出库单据

```sql
-- 出库单
outbound_order (
  id, order_no, biz_type, warehouse_id, owner_id, customer_id,
  status, remark,
  created_by, created_at, updated_at, deleted
)
-- biz_type: SALES / PRODUCTION_PICK / TRANSFER / BORROW / OTHER
-- status: NEW / ALLOCATED / PICKING / PICKED / REVIEWING / PACKED / SHIPPED / CANCELLED

-- 出库单明细
outbound_order_item (
  id, order_id, sku_id,
  required_qty, allocated_qty, picked_qty,
  batch_no, status,
  created_at, updated_at
)

-- 拣货任务
pick_task (
  id, order_id, order_item_id, sku_id,
  location_id, batch_no,
  required_qty, picked_qty,
  status, operator_id, completed_at,
  created_at, updated_at
)
-- status: PENDING / IN_PROGRESS / COMPLETED / CANCELLED
```

### 3.5 库存核心

```sql
-- 库存汇总
-- 核心维度：仓库 + 货主 + SKU + 库位 + 批次 + 状态
inventory (
  id, warehouse_id, owner_id, sku_id, location_id,
  batch_no, serial_no, stock_status,
  qty_on_hand, qty_available, qty_locked, qty_in_transit,
  production_date, expiry_date,
  version,  -- 乐观锁
  created_at, updated_at
)
-- stock_status: PENDING_QC / QUALIFIED / FROZEN / DEFECTIVE / LOCKED / IN_TRANSIT
-- 联合索引: (warehouse_id, sku_id, location_id, batch_no, stock_status)

-- 库存流水
inventory_transaction (
  id, biz_type, biz_no,
  warehouse_id, owner_id, sku_id, location_id,
  batch_no, serial_no,
  change_qty, before_qty, after_qty,
  operator_id, operate_time, remark,
  created_at
)
-- biz_type: INBOUND / OUTBOUND / PUTAWAY / PICK / STOCKTAKE_ADJUST / FREEZE / UNFREEZE / MOVE

-- 库存锁定明细
inventory_lock (
  id, inventory_id, biz_type, biz_no,
  locked_qty, status,
  created_at, updated_at
)
-- status: LOCKED / RELEASED / CONSUMED
```

### 3.6 盘点

```sql
-- 盘点单
stocktake_order (
  id, order_no, warehouse_id,
  stocktake_type, stocktake_method, status, remark,
  created_by, created_at, updated_at, deleted
)
-- stocktake_type: FULL / PARTIAL / CYCLE / DYNAMIC
-- stocktake_method: BLIND / OPEN
-- status: NEW / IN_PROGRESS / PENDING_REVIEW / REVIEWED / ADJUSTED / COMPLETED

-- 盘点明细
stocktake_order_item (
  id, order_id, location_id, sku_id, batch_no,
  system_qty, actual_qty, diff_qty, diff_reason, status,
  created_at, updated_at
)
```

---

## 4. 核心业务流程

### 4.1 入库流程

```
创建入库单 (status=NEW)
  ↓
收货确认 → 生成 receive_record → 增加暂存库存
  ↓ (status=PARTIAL_RECEIVED / RECEIVED)
生成 putaway_task → 推荐目标库位
  ↓ (status=PENDING_PUTAWAY)
执行上架 → 库存从暂存位转正式库位 → 写库存流水
  ↓ (status=PARTIAL_PUTAWAY / COMPLETED)
```

### 4.2 出库流程

```
创建出库单 (status=NEW)
  ↓
库存分配 → FIFO/FEFO 策略 → 锁定库存 → 生成 pick_task
  ↓ (status=ALLOCATED)
PDA 执行拣货 → 确认拣货数量
  ↓ (status=PICKING / PICKED)
复核
  ↓ (status=REVIEWING / PACKED)
确认发运 → 扣减库存 → 释放锁定 → 写库存流水
  ↓ (status=SHIPPED)
```

### 4.3 盘点流程

```
创建盘点单 (status=NEW)
  ↓
分配盘点范围（库位/SKU）
  ↓ (status=IN_PROGRESS)
PDA 盘点录入 actual_qty
  ↓
差异计算 (diff_qty = actual_qty - system_qty)
  ↓ (status=PENDING_REVIEW)
主管审核
  ↓ (status=REVIEWED)
库存调整 → 写库存流水
  ↓ (status=ADJUSTED / COMPLETED)
```

### 4.4 服务边界

| 服务 | 职责 |
|------|------|
| `InboundOrderService` | 入库单 CRUD、收货确认、状态流转 |
| `PutawayTaskService` | 上架任务生成、库位推荐、上架确认 |
| `OutboundOrderService` | 出库单 CRUD、分配触发、发运确认、状态流转 |
| `PickTaskService` | 拣货任务生成、拣货确认 |
| `InventoryService` | 库存增减、库位转移、冻结/解冻、流水记录 |
| `InventoryAllocationService` | FIFO/FEFO 分配、库存锁定/释放 |
| `StocktakeOrderService` | 盘点单 CRUD、差异审核、调整触发 |

原则：
- 单据服务负责"单据状态机"
- 库存服务负责"库存数量变化"
- 所有库存变化必须通过 `InventoryService`
- 所有状态流转必须经过对应 `*OrderService`

---

## 5. 接口设计

统一响应格式：
```json
{
  "code": 200,
  "message": "success",
  "data": {}
}
```

分页格式：
```json
{
  "code": 200,
  "message": "success",
  "data": {
    "total": 100,
    "pageNo": 1,
    "pageSize": 20,
    "list": []
  }
}
```

### 5.1 认证与权限

| 方法 | 路径 | 说明 |
|------|------|------|
| POST | /api/auth/login | 登录 |
| GET | /api/auth/me | 当前用户信息 |
| POST | /api/auth/logout | 登出 |
| GET | /api/system/users | 用户列表 |
| POST | /api/system/users | 创建用户 |
| PUT | /api/system/users/{id} | 更新用户 |
| DELETE | /api/system/users/{id} | 删除用户 |
| GET | /api/system/roles | 角色列表 |
| POST | /api/system/roles | 创建角色 |
| GET | /api/system/menus | 菜单树 |
| POST | /api/system/menus | 创建菜单 |

### 5.2 基础资料

| 方法 | 路径 | 说明 |
|------|------|------|
| GET/POST | /api/warehouses | 仓库列表/创建 |
| PUT/DELETE | /api/warehouses/{id} | 更新/删除 |
| GET/POST | /api/zones | 库区列表/创建 |
| GET/POST | /api/locations | 库位列表/创建 |
| GET/POST | /api/skus | SKU 列表/创建 |
| GET/POST | /api/owners | 货主列表/创建 |
| GET/POST | /api/suppliers | 供应商列表/创建 |
| GET/POST | /api/customers | 客户列表/创建 |

### 5.3 入库管理

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | /api/inbound-orders | 入库单列表 |
| POST | /api/inbound-orders | 创建入库单 |
| GET | /api/inbound-orders/{id} | 入库单详情 |
| PUT | /api/inbound-orders/{id} | 更新入库单 |
| POST | /api/inbound-orders/{id}/receive | 收货确认 |
| POST | /api/inbound-orders/{id}/cancel | 取消入库单 |
| GET | /api/putaway-tasks | 上架任务列表 |
| POST | /api/putaway-tasks/{id}/confirm | 确认上架 |

### 5.4 出库管理

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | /api/outbound-orders | 出库单列表 |
| POST | /api/outbound-orders | 创建出库单 |
| GET | /api/outbound-orders/{id} | 出库单详情 |
| POST | /api/outbound-orders/{id}/allocate | 库存分配 |
| POST | /api/outbound-orders/{id}/cancel | 取消出库单 |
| POST | /api/outbound-orders/{id}/ship | 确认发运 |
| GET | /api/pick-tasks | 拣货任务列表 |
| POST | /api/pick-tasks/{id}/confirm | 确认拣货 |

### 5.5 库存管理

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | /api/inventory | 库存查询 |
| GET | /api/inventory/transactions | 库存流水 |
| POST | /api/inventory/freeze | 冻结库存 |
| POST | /api/inventory/unfreeze | 解冻库存 |
| POST | /api/inventory/adjust | 库存调整 |

### 5.6 盘点管理

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | /api/stocktakes | 盘点单列表 |
| POST | /api/stocktakes | 创建盘点单 |
| GET | /api/stocktakes/{id} | 盘点单详情 |
| POST | /api/stocktakes/{id}/count | 录入盘点结果 |
| POST | /api/stocktakes/{id}/review | 审核盘点 |
| POST | /api/stocktakes/{id}/adjust | 执行调整 |

---

## 6. 前端页面

### 6.1 Web 管理端

#### 系统管理
- 登录页
- 首页 Dashboard（库存概览、今日出入库统计）
- 用户管理
- 角色管理
- 菜单权限管理

#### 基础资料
- 仓库管理（列表 + 新增/编辑弹窗）
- 库区管理
- 库位管理
- SKU 管理
- 货主管理
- 供应商管理
- 客户管理

#### 业务管理
- 入库单列表 / 详情 / 创建
- 上架任务列表
- 出库单列表 / 详情 / 创建
- 拣货任务列表
- 库存查询（多维度筛选）
- 库存流水
- 盘点单列表 / 详情 / 创建

### 6.2 PDA H5 端

第一阶段做移动端 H5/PWA，复用 Vue 3 技术栈，支持浏览器扫码。

页面：
- 登录
- 收货（扫单据码 → 扫商品码 → 输入数量）
- 上架（扫任务 → 扫目标库位 → 确认）
- 拣货（扫任务 → 扫库位 → 扫商品 → 确认数量）
- 盘点（扫库位 → 扫商品 → 输入实际数量）

---

## 7. 安全设计

- JWT 无状态认证，access token 有效期 2 小时，refresh token 7 天
- Spring Security 接口级权限控制
- RBAC 模型：用户 → 角色 → 菜单/权限
- 数据权限：按仓库隔离（用户绑定 warehouse_id）
- 密码 BCrypt 加密
- 操作日志：AOP 拦截关键操作，记录到 sys_operation_log

---

## 8. 库存事务设计

### 原则

1. 所有库存变化必须通过 `InventoryService` 统一入口
2. 每次变化同时写 `inventory`（汇总）和 `inventory_transaction`（流水）
3. 使用乐观锁（version 字段）防止并发超卖
4. 出库分配时先锁定，发运时再扣减
5. 取消单据时释放锁定
6. 关键写接口使用幂等 token（Redis 去重）

### 库存变化矩阵

| 场景 | qty_on_hand | qty_available | qty_locked | qty_in_transit |
|------|-------------|---------------|------------|----------------|
| 收货入库 | +n | +n | - | - |
| 出库分配 | - | -n | +n | - |
| 拣货发运 | -n | - | -n | - |
| 取消分配 | - | +n | -n | - |
| 盘盈调整 | +n | +n | - | - |
| 盘亏调整 | -n | -n | - | - |
| 冻结 | - | -n | +n | - |
| 解冻 | - | +n | -n | - |

---

## 9. 非功能设计

### 性能
- 热点库存使用 Redis 缓存，写操作先更新 DB 再删缓存
- 列表查询统一分页，避免全表扫描
- 大量数据导出使用异步任务 + 文件下载
- 库存表联合索引：`(warehouse_id, sku_id, location_id, batch_no, stock_status)`

### 可用性
- 关键写接口幂等（Redis token 去重）
- 全局异常处理 + 统一错误码
- 接口日志记录请求/响应（脱敏）

### 安全性
- RBAC 权限控制
- 全量操作日志审计
- 敏感接口鉴权
- 重要数据变更留痕

### 可维护性
- 单据状态机统一化
- 业务模块包内分层
- 统一编码规则
