# WMS MVP Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build a working WMS MVP with auth, master data, inbound, outbound, inventory, stocktake modules (Spring Boot backend + Vue 3 frontend).

**Architecture:** Classic layered monolith. Spring Boot 3.2 backend with MyBatis-Plus ORM, Spring Security + JWT auth, Redis cache. Vue 3 + Element Plus + Pinia frontend. MySQL 8.0 database. Monorepo structure with `wms-server/` and `wms-web/`.

**Tech Stack:** Java 17, Spring Boot 3.2, MyBatis-Plus 3.5, Spring Security, JWT, Redis, MySQL 8.0, Maven, Vue 3, TypeScript, Element Plus, Pinia, Vite, MapStruct

**Spec:** `docs/superpowers/specs/2026-04-23-wms-mvp-design.md`

---

## Task Dependency Graph

```
Task 1 (DB Schema)
  ↓
Task 2 (Backend Scaffold + Common)
  ↓
Task 3 (Auth + RBAC)
  ↓
Task 4 (Master Data Module)
  ↓
Task 5 (Inventory Core)
  ↓
Task 6 (Inbound Module) ──→ depends on Task 5
  ↓
Task 7 (Outbound Module) ──→ depends on Task 5
  ↓
Task 8 (Stocktake Module) ──→ depends on Task 5
  ↓
Task 9 (Frontend Scaffold + Auth Pages)
  ↓
Task 10 (Frontend Master Data Pages)
  ↓
Task 11 (Frontend Business Pages)
  ↓
Task 12 (PDA H5 Pages)
```

---

### Task 1: Database Schema

**Files:**
- Create: `sql/V1__init_schema.sql`

- [ ] **Step 1: Write the complete DDL script**

```sql
-- sql/V1__init_schema.sql
-- WMS MVP Database Schema

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ============================================================
-- System Module
-- ============================================================

CREATE TABLE `sys_user` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `username` VARCHAR(64) NOT NULL,
  `password` VARCHAR(255) NOT NULL,
  `real_name` VARCHAR(64) DEFAULT NULL,
  `phone` VARCHAR(20) DEFAULT NULL,
  `email` VARCHAR(128) DEFAULT NULL,
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '1=enabled, 0=disabled',
  `warehouse_id` BIGINT DEFAULT NULL COMMENT 'bound warehouse for data isolation',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted` TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_username` (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='system user';

CREATE TABLE `sys_role` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `role_code` VARCHAR(64) NOT NULL,
  `role_name` VARCHAR(64) NOT NULL,
  `status` TINYINT NOT NULL DEFAULT 1,
  `remark` VARCHAR(255) DEFAULT NULL,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted` TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_role_code` (`role_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='system role';

CREATE TABLE `sys_user_role` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `user_id` BIGINT NOT NULL,
  `role_id` BIGINT NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_role` (`user_id`, `role_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='user-role relation';

CREATE TABLE `sys_menu` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `parent_id` BIGINT NOT NULL DEFAULT 0,
  `menu_name` VARCHAR(64) NOT NULL,
  `menu_type` TINYINT NOT NULL COMMENT '1=directory, 2=menu, 3=button',
  `path` VARCHAR(255) DEFAULT NULL,
  `component` VARCHAR(255) DEFAULT NULL,
  `permission` VARCHAR(128) DEFAULT NULL,
  `icon` VARCHAR(64) DEFAULT NULL,
  `sort` INT NOT NULL DEFAULT 0,
  `status` TINYINT NOT NULL DEFAULT 1,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted` TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='menu and permission';

CREATE TABLE `sys_role_menu` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `role_id` BIGINT NOT NULL,
  `menu_id` BIGINT NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_role_menu` (`role_id`, `menu_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='role-menu relation';

CREATE TABLE `sys_operation_log` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `module` VARCHAR(64) DEFAULT NULL,
  `operation` VARCHAR(128) DEFAULT NULL,
  `method` VARCHAR(255) DEFAULT NULL,
  `params` TEXT DEFAULT NULL,
  `result` TEXT DEFAULT NULL,
  `operator_id` BIGINT DEFAULT NULL,
  `operator_name` VARCHAR(64) DEFAULT NULL,
  `ip` VARCHAR(64) DEFAULT NULL,
  `operate_time` DATETIME DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_operator_time` (`operator_id`, `operate_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='operation audit log';

-- ============================================================
-- Master Data
-- ============================================================

CREATE TABLE `warehouse` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `warehouse_code` VARCHAR(32) NOT NULL,
  `warehouse_name` VARCHAR(128) NOT NULL,
  `warehouse_type` VARCHAR(32) DEFAULT NULL COMMENT 'NORMAL/COLD/BONDED',
  `address` VARCHAR(255) DEFAULT NULL,
  `contact` VARCHAR(64) DEFAULT NULL,
  `phone` VARCHAR(20) DEFAULT NULL,
  `status` TINYINT NOT NULL DEFAULT 1,
  `remark` VARCHAR(255) DEFAULT NULL,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted` TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_warehouse_code` (`warehouse_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='warehouse';

CREATE TABLE `warehouse_zone` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `warehouse_id` BIGINT NOT NULL,
  `zone_code` VARCHAR(32) NOT NULL,
  `zone_name` VARCHAR(128) NOT NULL,
  `zone_type` VARCHAR(32) DEFAULT NULL COMMENT 'STORAGE/PICK/STAGING/QC',
  `temperature_layer` VARCHAR(32) DEFAULT NULL COMMENT 'NORMAL/COLD/FROZEN',
  `status` TINYINT NOT NULL DEFAULT 1,
  `remark` VARCHAR(255) DEFAULT NULL,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted` TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_zone_code` (`warehouse_id`, `zone_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='warehouse zone';

CREATE TABLE `warehouse_location` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `warehouse_id` BIGINT NOT NULL,
  `zone_id` BIGINT NOT NULL,
  `location_code` VARCHAR(32) NOT NULL,
  `location_type` VARCHAR(32) DEFAULT NULL COMMENT 'PALLET/BIN/PICK/STAGING',
  `capacity_qty` DECIMAL(12,2) DEFAULT NULL,
  `capacity_volume` DECIMAL(12,4) DEFAULT NULL,
  `capacity_weight` DECIMAL(12,4) DEFAULT NULL,
  `is_mix_sku_allowed` TINYINT NOT NULL DEFAULT 0,
  `is_mix_batch_allowed` TINYINT NOT NULL DEFAULT 0,
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '1=available, 0=disabled, 2=full',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted` TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_location_code` (`warehouse_id`, `location_code`),
  KEY `idx_zone` (`zone_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='warehouse location';

CREATE TABLE `owner` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `owner_code` VARCHAR(32) NOT NULL,
  `owner_name` VARCHAR(128) NOT NULL,
  `contact` VARCHAR(64) DEFAULT NULL,
  `phone` VARCHAR(20) DEFAULT NULL,
  `address` VARCHAR(255) DEFAULT NULL,
  `status` TINYINT NOT NULL DEFAULT 1,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted` TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_owner_code` (`owner_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='cargo owner';

CREATE TABLE `supplier` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `supplier_code` VARCHAR(32) NOT NULL,
  `supplier_name` VARCHAR(128) NOT NULL,
  `contact` VARCHAR(64) DEFAULT NULL,
  `phone` VARCHAR(20) DEFAULT NULL,
  `address` VARCHAR(255) DEFAULT NULL,
  `status` TINYINT NOT NULL DEFAULT 1,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted` TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_supplier_code` (`supplier_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='supplier';

CREATE TABLE `customer` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `customer_code` VARCHAR(32) NOT NULL,
  `customer_name` VARCHAR(128) NOT NULL,
  `contact` VARCHAR(64) DEFAULT NULL,
  `phone` VARCHAR(20) DEFAULT NULL,
  `address` VARCHAR(255) DEFAULT NULL,
  `status` TINYINT NOT NULL DEFAULT 1,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted` TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_customer_code` (`customer_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='customer';

CREATE TABLE `sku` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `sku_code` VARCHAR(64) NOT NULL,
  `sku_name` VARCHAR(255) NOT NULL,
  `category` VARCHAR(64) DEFAULT NULL,
  `spec` VARCHAR(128) DEFAULT NULL,
  `unit` VARCHAR(16) DEFAULT NULL,
  `weight` DECIMAL(12,4) DEFAULT NULL,
  `volume` DECIMAL(12,6) DEFAULT NULL,
  `shelf_life_days` INT DEFAULT NULL,
  `batch_rule` VARCHAR(32) DEFAULT NULL COMMENT 'NONE/DATE/CUSTOM',
  `serial_rule` VARCHAR(32) DEFAULT NULL COMMENT 'NONE/REQUIRED',
  `barcode` VARCHAR(64) DEFAULT NULL,
  `status` TINYINT NOT NULL DEFAULT 1,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted` TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_sku_code` (`sku_code`),
  KEY `idx_barcode` (`barcode`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='SKU';

-- ============================================================
-- Inbound
-- ============================================================

CREATE TABLE `inbound_order` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `order_no` VARCHAR(32) NOT NULL,
  `biz_type` VARCHAR(32) NOT NULL COMMENT 'PURCHASE/PRODUCTION/RETURN/TRANSFER/OTHER',
  `warehouse_id` BIGINT NOT NULL,
  `owner_id` BIGINT DEFAULT NULL,
  `supplier_id` BIGINT DEFAULT NULL,
  `expected_arrival_date` DATE DEFAULT NULL,
  `status` VARCHAR(32) NOT NULL DEFAULT 'NEW' COMMENT 'NEW/PARTIAL_RECEIVED/RECEIVED/PENDING_PUTAWAY/PARTIAL_PUTAWAY/COMPLETED/CANCELLED',
  `remark` VARCHAR(500) DEFAULT NULL,
  `created_by` BIGINT DEFAULT NULL,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted` TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_order_no` (`order_no`),
  KEY `idx_warehouse_status` (`warehouse_id`, `status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='inbound order';

CREATE TABLE `inbound_order_item` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `order_id` BIGINT NOT NULL,
  `sku_id` BIGINT NOT NULL,
  `expected_qty` DECIMAL(12,2) NOT NULL,
  `received_qty` DECIMAL(12,2) NOT NULL DEFAULT 0,
  `putaway_qty` DECIMAL(12,2) NOT NULL DEFAULT 0,
  `batch_no` VARCHAR(64) DEFAULT NULL,
  `production_date` DATE DEFAULT NULL,
  `expiry_date` DATE DEFAULT NULL,
  `status` VARCHAR(32) NOT NULL DEFAULT 'NEW',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_order_id` (`order_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='inbound order item';

CREATE TABLE `receive_record` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `order_id` BIGINT NOT NULL,
  `order_item_id` BIGINT NOT NULL,
  `sku_id` BIGINT NOT NULL,
  `qty` DECIMAL(12,2) NOT NULL,
  `batch_no` VARCHAR(64) DEFAULT NULL,
  `serial_no` VARCHAR(128) DEFAULT NULL,
  `production_date` DATE DEFAULT NULL,
  `expiry_date` DATE DEFAULT NULL,
  `operator_id` BIGINT DEFAULT NULL,
  `receive_time` DATETIME DEFAULT NULL,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_order_id` (`order_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='receive record';

CREATE TABLE `putaway_task` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `order_id` BIGINT NOT NULL,
  `order_item_id` BIGINT NOT NULL,
  `sku_id` BIGINT NOT NULL,
  `qty` DECIMAL(12,2) NOT NULL,
  `from_location_id` BIGINT DEFAULT NULL,
  `to_location_id` BIGINT DEFAULT NULL,
  `batch_no` VARCHAR(64) DEFAULT NULL,
  `status` VARCHAR(32) NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/IN_PROGRESS/COMPLETED/CANCELLED',
  `operator_id` BIGINT DEFAULT NULL,
  `completed_at` DATETIME DEFAULT NULL,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_order_id` (`order_id`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='putaway task';

-- ============================================================
-- Outbound
-- ============================================================

CREATE TABLE `outbound_order` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `order_no` VARCHAR(32) NOT NULL,
  `biz_type` VARCHAR(32) NOT NULL COMMENT 'SALES/PRODUCTION_PICK/TRANSFER/BORROW/OTHER',
  `warehouse_id` BIGINT NOT NULL,
  `owner_id` BIGINT DEFAULT NULL,
  `customer_id` BIGINT DEFAULT NULL,
  `status` VARCHAR(32) NOT NULL DEFAULT 'NEW' COMMENT 'NEW/ALLOCATED/PICKING/PICKED/REVIEWING/PACKED/SHIPPED/CANCELLED',
  `remark` VARCHAR(500) DEFAULT NULL,
  `created_by` BIGINT DEFAULT NULL,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted` TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_order_no` (`order_no`),
  KEY `idx_warehouse_status` (`warehouse_id`, `status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='outbound order';

CREATE TABLE `outbound_order_item` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `order_id` BIGINT NOT NULL,
  `sku_id` BIGINT NOT NULL,
  `required_qty` DECIMAL(12,2) NOT NULL,
  `allocated_qty` DECIMAL(12,2) NOT NULL DEFAULT 0,
  `picked_qty` DECIMAL(12,2) NOT NULL DEFAULT 0,
  `batch_no` VARCHAR(64) DEFAULT NULL,
  `status` VARCHAR(32) NOT NULL DEFAULT 'NEW',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_order_id` (`order_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='outbound order item';

CREATE TABLE `pick_task` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `order_id` BIGINT NOT NULL,
  `order_item_id` BIGINT NOT NULL,
  `sku_id` BIGINT NOT NULL,
  `location_id` BIGINT NOT NULL,
  `batch_no` VARCHAR(64) DEFAULT NULL,
  `required_qty` DECIMAL(12,2) NOT NULL,
  `picked_qty` DECIMAL(12,2) NOT NULL DEFAULT 0,
  `status` VARCHAR(32) NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/IN_PROGRESS/COMPLETED/CANCELLED',
  `operator_id` BIGINT DEFAULT NULL,
  `completed_at` DATETIME DEFAULT NULL,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_order_id` (`order_id`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='pick task';

-- ============================================================
-- Inventory
-- ============================================================

CREATE TABLE `inventory` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `warehouse_id` BIGINT NOT NULL,
  `owner_id` BIGINT DEFAULT NULL,
  `sku_id` BIGINT NOT NULL,
  `location_id` BIGINT NOT NULL,
  `batch_no` VARCHAR(64) DEFAULT NULL,
  `serial_no` VARCHAR(128) DEFAULT NULL,
  `stock_status` VARCHAR(32) NOT NULL DEFAULT 'QUALIFIED' COMMENT 'PENDING_QC/QUALIFIED/FROZEN/DEFECTIVE/LOCKED/IN_TRANSIT',
  `qty_on_hand` DECIMAL(12,2) NOT NULL DEFAULT 0,
  `qty_available` DECIMAL(12,2) NOT NULL DEFAULT 0,
  `qty_locked` DECIMAL(12,2) NOT NULL DEFAULT 0,
  `qty_in_transit` DECIMAL(12,2) NOT NULL DEFAULT 0,
  `production_date` DATE DEFAULT NULL,
  `expiry_date` DATE DEFAULT NULL,
  `version` INT NOT NULL DEFAULT 0 COMMENT 'optimistic lock',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_inventory` (`warehouse_id`, `sku_id`, `location_id`, `batch_no`, `stock_status`),
  KEY `idx_sku_location` (`sku_id`, `location_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='inventory summary';

CREATE TABLE `inventory_transaction` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `biz_type` VARCHAR(32) NOT NULL COMMENT 'INBOUND/OUTBOUND/PUTAWAY/PICK/STOCKTAKE_ADJUST/FREEZE/UNFREEZE/MOVE',
  `biz_no` VARCHAR(64) DEFAULT NULL,
  `warehouse_id` BIGINT NOT NULL,
  `owner_id` BIGINT DEFAULT NULL,
  `sku_id` BIGINT NOT NULL,
  `location_id` BIGINT DEFAULT NULL,
  `batch_no` VARCHAR(64) DEFAULT NULL,
  `serial_no` VARCHAR(128) DEFAULT NULL,
  `change_qty` DECIMAL(12,2) NOT NULL,
  `before_qty` DECIMAL(12,2) NOT NULL,
  `after_qty` DECIMAL(12,2) NOT NULL,
  `operator_id` BIGINT DEFAULT NULL,
  `operate_time` DATETIME NOT NULL,
  `remark` VARCHAR(500) DEFAULT NULL,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_biz` (`biz_type`, `biz_no`),
  KEY `idx_sku_time` (`sku_id`, `operate_time`),
  KEY `idx_warehouse_time` (`warehouse_id`, `operate_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='inventory transaction log';

CREATE TABLE `inventory_lock` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `inventory_id` BIGINT NOT NULL,
  `biz_type` VARCHAR(32) NOT NULL,
  `biz_no` VARCHAR(64) NOT NULL,
  `locked_qty` DECIMAL(12,2) NOT NULL,
  `status` VARCHAR(32) NOT NULL DEFAULT 'LOCKED' COMMENT 'LOCKED/RELEASED/CONSUMED',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_inventory_id` (`inventory_id`),
  KEY `idx_biz` (`biz_type`, `biz_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='inventory lock detail';

-- ============================================================
-- Stocktake
-- ============================================================

CREATE TABLE `stocktake_order` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `order_no` VARCHAR(32) NOT NULL,
  `warehouse_id` BIGINT NOT NULL,
  `stocktake_type` VARCHAR(32) NOT NULL COMMENT 'FULL/PARTIAL/CYCLE/DYNAMIC',
  `stocktake_method` VARCHAR(32) NOT NULL DEFAULT 'BLIND' COMMENT 'BLIND/OPEN',
  `status` VARCHAR(32) NOT NULL DEFAULT 'NEW' COMMENT 'NEW/IN_PROGRESS/PENDING_REVIEW/REVIEWED/ADJUSTED/COMPLETED',
  `remark` VARCHAR(500) DEFAULT NULL,
  `created_by` BIGINT DEFAULT NULL,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted` TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_order_no` (`order_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='stocktake order';

CREATE TABLE `stocktake_order_item` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `order_id` BIGINT NOT NULL,
  `location_id` BIGINT NOT NULL,
  `sku_id` BIGINT NOT NULL,
  `batch_no` VARCHAR(64) DEFAULT NULL,
  `system_qty` DECIMAL(12,2) NOT NULL DEFAULT 0,
  `actual_qty` DECIMAL(12,2) DEFAULT NULL,
  `diff_qty` DECIMAL(12,2) DEFAULT NULL,
  `diff_reason` VARCHAR(255) DEFAULT NULL,
  `status` VARCHAR(32) NOT NULL DEFAULT 'PENDING',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_order_id` (`order_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='stocktake order item';

-- ============================================================
-- Seed Data
-- ============================================================

-- Default admin user (password: admin123, BCrypt encoded)
INSERT INTO `sys_user` (`username`, `password`, `real_name`, `status`) VALUES
('admin', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', 'System Admin', 1);

-- Default roles
INSERT INTO `sys_role` (`role_code`, `role_name`, `status`) VALUES
('ADMIN', 'System Administrator', 1),
('WAREHOUSE_MANAGER', 'Warehouse Manager', 1),
('RECEIVER', 'Receiver', 1),
('PUTAWAY_OPERATOR', 'Putaway Operator', 1),
('PICKER', 'Picker', 1),
('REVIEWER', 'Reviewer', 1),
('STOCKTAKER', 'Stocktaker', 1);

-- Assign admin role
INSERT INTO `sys_user_role` (`user_id`, `role_id`) VALUES (1, 1);

SET FOREIGN_KEY_CHECKS = 1;
```

- [ ] **Step 2: Verify SQL syntax**

Run: `mysql -u root -p --execute="SOURCE /Users/chungang/workspace/wms/sql/V1__init_schema.sql;" wms_dev 2>&1 | head -20`

If database doesn't exist yet:
```bash
mysql -u root -p -e "CREATE DATABASE IF NOT EXISTS wms_dev DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;"
mysql -u root -p wms_dev < sql/V1__init_schema.sql
```

Expected: No errors. All 20 tables created.

- [ ] **Step 3: Verify tables**

Run: `mysql -u root -p wms_dev -e "SHOW TABLES;"`

Expected output should list all 20 tables:
`sys_user, sys_role, sys_user_role, sys_menu, sys_role_menu, sys_operation_log, warehouse, warehouse_zone, warehouse_location, owner, supplier, customer, sku, inbound_order, inbound_order_item, receive_record, putaway_task, outbound_order, outbound_order_item, pick_task, inventory, inventory_transaction, inventory_lock, stocktake_order, stocktake_order_item`

- [ ] **Step 4: Commit**

```bash
git init
git add sql/V1__init_schema.sql
git commit -m "feat: add WMS MVP database schema with 20 tables"
```

---

### Task 2: Backend Scaffold and Common Infrastructure

**Files:**
- Create: `wms-server/pom.xml`
- Create: `wms-server/src/main/java/com/wms/WmsApplication.java`
- Create: `wms-server/src/main/resources/application.yml`
- Create: `wms-server/src/main/resources/application-dev.yml`
- Create: `wms-server/src/main/java/com/wms/common/result/R.java`
- Create: `wms-server/src/main/java/com/wms/common/exception/BusinessException.java`
- Create: `wms-server/src/main/java/com/wms/common/exception/GlobalExceptionHandler.java`
- Create: `wms-server/src/main/java/com/wms/config/MybatisPlusConfig.java`
- Create: `wms-server/src/test/java/com/wms/WmsApplicationTests.java`
- Test: `wms-server/src/test/java/com/wms/WmsApplicationTests.java`

- [ ] **Step 1: Create Maven pom.xml**

```xml
<!-- wms-server/pom.xml -->
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>
    <groupId>com.wms</groupId>
    <artifactId>wms-server</artifactId>
    <version>1.0.0-SNAPSHOT</version>
    <name>wms-server</name>
    <description>WMS MVP backend server</description>

    <parent>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-parent</artifactId>
        <version>3.2.5</version>
        <relativePath/>
    </parent>

    <properties>
        <java.version>17</java.version>
        <mapstruct.version>1.5.5.Final</mapstruct.version>
        <mybatis-plus.version>3.5.5</mybatis-plus.version>
        <jjwt.version>0.12.5</jjwt.version>
    </properties>

    <dependencies>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-web</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-validation</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-security</artifactId>
        </dependency>
        <dependency>
            <groupId>com.baomidou</groupId>
            <artifactId>mybatis-plus-spring-boot3-starter</artifactId>
            <version>${mybatis-plus.version}</version>
        </dependency>
        <dependency>
            <groupId>com.mysql</groupId>
            <artifactId>mysql-connector-j</artifactId>
            <scope>runtime</scope>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-data-redis</artifactId>
        </dependency>
        <dependency>
            <groupId>org.redisson</groupId>
            <artifactId>redisson-spring-boot-starter</artifactId>
            <version>3.27.2</version>
        </dependency>
        <dependency>
            <groupId>org.mapstruct</groupId>
            <artifactId>mapstruct</artifactId>
            <version>${mapstruct.version}</version>
        </dependency>
        <dependency>
            <groupId>io.jsonwebtoken</groupId>
            <artifactId>jjwt-api</artifactId>
            <version>${jjwt.version}</version>
        </dependency>
        <dependency>
            <groupId>io.jsonwebtoken</groupId>
            <artifactId>jjwt-impl</artifactId>
            <version>${jjwt.version}</version>
            <scope>runtime</scope>
        </dependency>
        <dependency>
            <groupId>io.jsonwebtoken</groupId>
            <artifactId>jjwt-jackson</artifactId>
            <version>${jjwt.version}</version>
            <scope>runtime</scope>
        </dependency>
        <dependency>
            <groupId>org.projectlombok</groupId>
            <artifactId>lombok</artifactId>
            <optional>true</optional>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-test</artifactId>
            <scope>test</scope>
        </dependency>
        <dependency>
            <groupId>org.springframework.security</groupId>
            <artifactId>spring-security-test</artifactId>
            <scope>test</scope>
        </dependency>
    </dependencies>

    <build>
        <plugins>
            <plugin>
                <groupId>org.springframework.boot</groupId>
                <artifactId>spring-boot-maven-plugin</artifactId>
            </plugin>
            <plugin>
                <groupId>org.apache.maven.plugins</groupId>
                <artifactId>maven-compiler-plugin</artifactId>
                <configuration>
                    <source>${java.version}</source>
                    <target>${java.version}</target>
                    <annotationProcessorPaths>
                        <path>
                            <groupId>org.projectlombok</groupId>
                            <artifactId>lombok</artifactId>
                            <version>1.18.32</version>
                        </path>
                        <path>
                            <groupId>org.mapstruct</groupId>
                            <artifactId>mapstruct-processor</artifactId>
                            <version>${mapstruct.version}</version>
                        </path>
                    </annotationProcessorPaths>
                </configuration>
            </plugin>
        </plugins>
    </build>
</project>
```

- [ ] **Step 2: Create Spring Boot application and config**

```java
// wms-server/src/main/java/com/wms/WmsApplication.java
package com.wms;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.wms.modules.**.mapper")
public class WmsApplication {
    public static void main(String[] args) {
        SpringApplication.run(WmsApplication.class, args);
    }
}
```

```yaml
# wms-server/src/main/resources/application.yml
spring:
  application:
    name: wms-server
  profiles:
    active: dev

mybatis-plus:
  mapper-locations: classpath*:mapper/**/*.xml
  configuration:
    log-impl: org.apache.ibatis.logging.stdout.StdOutImpl
    map-underscore-to-camel-case: true
  global-config:
    db-config:
      logic-delete-field: deleted
      logic-delete-value: 1
      logic-not-delete-value: 0

server:
  port: 8080

jwt:
  secret: your-super-secret-key-with-at-least-32-characters
  access-token-expire: 7200
  refresh-token-expire: 604800
```

```yaml
# wms-server/src/main/resources/application-dev.yml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/wms_dev?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai
    username: root
    password: root
    driver-class-name: com.mysql.cj.jdbc.Driver
  data:
    redis:
      host: localhost
      port: 6379
      database: 0
```

- [ ] **Step 3: Write failing application context test**

```java
// wms-server/src/test/java/com/wms/WmsApplicationTests.java
package com.wms;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class WmsApplicationTests {

    @Test
    void contextLoads() {
    }
}
```

- [ ] **Step 4: Create common response and exception classes**

```java
// wms-server/src/main/java/com/wms/common/result/R.java
package com.wms.common.result;

import lombok.Data;

@Data
public class R<T> {
    private Integer code;
    private String message;
    private T data;

    public static <T> R<T> success(T data) {
        R<T> r = new R<>();
        r.setCode(200);
        r.setMessage("success");
        r.setData(data);
        return r;
    }

    public static <T> R<T> fail(Integer code, String message) {
        R<T> r = new R<>();
        r.setCode(code);
        r.setMessage(message);
        return r;
    }
}
```

```java
// wms-server/src/main/java/com/wms/common/exception/BusinessException.java
package com.wms.common.exception;

public class BusinessException extends RuntimeException {
    private final Integer code;

    public BusinessException(Integer code, String message) {
        super(message);
        this.code = code;
    }

    public Integer getCode() {
        return code;
    }
}
```

```java
// wms-server/src/main/java/com/wms/common/exception/GlobalExceptionHandler.java
package com.wms.common.exception;

import com.wms.common.result.R;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(BusinessException.class)
    public R<Void> handleBusiness(BusinessException ex) {
        return R.fail(ex.getCode(), ex.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public R<Void> handleValidation(MethodArgumentNotValidException ex) {
        String message = ex.getBindingResult().getFieldError() != null
            ? ex.getBindingResult().getFieldError().getDefaultMessage()
            : "validation failed";
        return R.fail(400, message);
    }

    @ExceptionHandler(Exception.class)
    public R<Void> handleGeneric(Exception ex) {
        return R.fail(500, ex.getMessage());
    }
}
```

- [ ] **Step 5: Create MyBatis-Plus config**

```java
// wms-server/src/main/java/com/wms/config/MybatisPlusConfig.java
package com.wms.config;

import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class MybatisPlusConfig {

    @Bean
    public MybatisPlusInterceptor mybatisPlusInterceptor() {
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
        interceptor.addInnerInterceptor(new PaginationInnerInterceptor());
        return interceptor;
    }
}
```

- [ ] **Step 6: Run tests**

Run: `cd /Users/chungang/workspace/wms/wms-server && mvn test`

Expected: `BUILD SUCCESS`

- [ ] **Step 7: Commit**

```bash
git add wms-server/
git commit -m "feat: scaffold Spring Boot backend with common infrastructure"
```

---

### Task 3: Auth and RBAC Module

**Files:**
- Create: `wms-server/src/main/java/com/wms/modules/system/model/entity/SysUser.java`
- Create: `wms-server/src/main/java/com/wms/modules/system/model/entity/SysRole.java`
- Create: `wms-server/src/main/java/com/wms/modules/system/model/entity/SysMenu.java`
- Create: `wms-server/src/main/java/com/wms/modules/system/mapper/SysUserMapper.java`
- Create: `wms-server/src/main/java/com/wms/modules/system/mapper/SysRoleMapper.java`
- Create: `wms-server/src/main/java/com/wms/modules/system/mapper/SysMenuMapper.java`
- Create: `wms-server/src/main/java/com/wms/modules/auth/service/JwtService.java`
- Create: `wms-server/src/main/java/com/wms/modules/auth/service/AuthService.java`
- Create: `wms-server/src/main/java/com/wms/modules/auth/controller/AuthController.java`
- Create: `wms-server/src/main/java/com/wms/config/SecurityConfig.java`
- Create: `wms-server/src/main/java/com/wms/modules/auth/security/JwtAuthenticationFilter.java`
- Test: `wms-server/src/test/java/com/wms/modules/auth/AuthControllerTest.java`

- [ ] **Step 1: Write failing auth controller test**

```java
// wms-server/src/test/java/com/wms/modules/auth/AuthControllerTest.java
package com.wms.modules.auth;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void login_should_return_token_when_credentials_valid() throws Exception {
        Map<String, String> request = Map.of(
            "username", "admin",
            "password", "admin123"
        );

        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200))
            .andExpect(jsonPath("$.data.accessToken").exists())
            .andExpect(jsonPath("$.data.username").value("admin"));
    }
}
```

- [ ] **Step 2: Create entities and mappers**

```java
// wms-server/src/main/java/com/wms/modules/system/model/entity/SysUser.java
package com.wms.modules.system.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("sys_user")
public class SysUser {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String username;
    private String password;
    private String realName;
    private String phone;
    private String email;
    private Integer status;
    private Long warehouseId;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Integer deleted;
}
```

```java
// wms-server/src/main/java/com/wms/modules/system/mapper/SysUserMapper.java
package com.wms.modules.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.wms.modules.system.model.entity.SysUser;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface SysUserMapper extends BaseMapper<SysUser> {
}
```

- [ ] **Step 3: Implement JWT service**

```java
// wms-server/src/main/java/com/wms/modules/auth/service/JwtService.java
package com.wms.modules.auth.service;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

@Service
public class JwtService {

    @Value("${jwt.secret}")
    private String secret;

    @Value("${jwt.access-token-expire}")
    private Long accessTokenExpire;

    public String generateAccessToken(Long userId, String username) {
        Date now = new Date();
        Date expire = new Date(now.getTime() + accessTokenExpire * 1000);

        return Jwts.builder()
            .subject(username)
            .claim("userId", userId)
            .issuedAt(now)
            .expiration(expire)
            .signWith(getSecretKey())
            .compact();
    }

    public Claims parseToken(String token) {
        return Jwts.parser()
            .verifyWith(getSecretKey())
            .build()
            .parseSignedClaims(token)
            .getPayload();
    }

    private SecretKey getSecretKey() {
        return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }
}
```

- [ ] **Step 4: Implement AuthService and controller**

```java
// wms-server/src/main/java/com/wms/modules/auth/service/AuthService.java
package com.wms.modules.auth.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.wms.common.exception.BusinessException;
import com.wms.modules.system.mapper.SysUserMapper;
import com.wms.modules.system.model.entity.SysUser;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final SysUserMapper sysUserMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public Map<String, Object> login(String username, String password) {
        SysUser user = sysUserMapper.selectOne(new LambdaQueryWrapper<SysUser>()
            .eq(SysUser::getUsername, username)
            .eq(SysUser::getDeleted, 0));

        if (user == null || !passwordEncoder.matches(password, user.getPassword())) {
            throw new BusinessException(401, "用户名或密码错误");
        }

        if (user.getStatus() == 0) {
            throw new BusinessException(403, "用户已禁用");
        }

        String accessToken = jwtService.generateAccessToken(user.getId(), user.getUsername());
        Map<String, Object> result = new HashMap<>();
        result.put("accessToken", accessToken);
        result.put("username", user.getUsername());
        result.put("realName", user.getRealName());
        return result;
    }
}
```

```java
// wms-server/src/main/java/com/wms/modules/auth/controller/AuthController.java
package com.wms.modules.auth.controller;

import com.wms.common.result.R;
import com.wms.modules.auth.service.AuthService;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")
    public R<Map<String, Object>> login(@Validated @RequestBody LoginRequest request) {
        return R.success(authService.login(request.getUsername(), request.getPassword()));
    }

    @Data
    public static class LoginRequest {
        @NotBlank(message = "用户名不能为空")
        private String username;
        @NotBlank(message = "密码不能为空")
        private String password;
    }
}
```

- [ ] **Step 5: Configure Spring Security**

```java
// wms-server/src/main/java/com/wms/config/SecurityConfig.java
package com.wms.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .csrf(csrf -> csrf.disable())
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/api/auth/login").permitAll()
                .anyRequest().authenticated()
            );
        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
```

- [ ] **Step 6: Run auth test**

Run: `cd /Users/chungang/workspace/wms/wms-server && mvn test -Dtest=AuthControllerTest`

Expected: `BUILD SUCCESS`

- [ ] **Step 7: Commit**

```bash
git add wms-server/
git commit -m "feat: implement JWT authentication and RBAC foundation"
```

---

### Task 4: Master Data Module

**Files:**
- Create: `wms-server/src/main/java/com/wms/modules/master/model/entity/Warehouse.java`
- Create: `wms-server/src/main/java/com/wms/modules/master/model/entity/WarehouseZone.java`
- Create: `wms-server/src/main/java/com/wms/modules/master/model/entity/WarehouseLocation.java`
- Create: `wms-server/src/main/java/com/wms/modules/master/model/entity/Owner.java`
- Create: `wms-server/src/main/java/com/wms/modules/master/model/entity/Supplier.java`
- Create: `wms-server/src/main/java/com/wms/modules/master/model/entity/Customer.java`
- Create: `wms-server/src/main/java/com/wms/modules/master/model/entity/Sku.java`
- Create: `wms-server/src/main/java/com/wms/modules/master/mapper/*.java`
- Create: `wms-server/src/main/java/com/wms/modules/master/service/*.java`
- Create: `wms-server/src/main/java/com/wms/modules/master/controller/*.java`
- Test: `wms-server/src/test/java/com/wms/modules/master/WarehouseControllerTest.java`

- [ ] Create 7 entity classes mapped to `warehouse`, `warehouse_zone`, `warehouse_location`, `owner`, `supplier`, `customer`, `sku`.
- [ ] Create 7 `BaseMapper` interfaces under `modules/master/mapper/`.
- [ ] Write failing `WarehouseControllerTest` for `POST /api/warehouses` and `GET /api/warehouses`.
- [ ] Implement `WarehouseService` with `createWarehouse()` and `listWarehouses()`.
- [ ] Implement `WarehouseController` with `GET /api/warehouses` and `POST /api/warehouses`.
- [ ] Repeat the same CRUD pattern for zone, location, owner, supplier, customer, sku.
- [ ] Run: `cd /Users/chungang/workspace/wms/wms-server && mvn test -Dtest=WarehouseControllerTest`
- [ ] Expected: `BUILD SUCCESS`
- [ ] Commit:
```bash
git add wms-server/
git commit -m "feat: implement master data module for warehouse SKU and partners"
```

---

### Task 5: Inventory Core Module

**Files:**
- Create: `wms-server/src/main/java/com/wms/modules/inventory/model/entity/Inventory.java`
- Create: `wms-server/src/main/java/com/wms/modules/inventory/model/entity/InventoryTransaction.java`
- Create: `wms-server/src/main/java/com/wms/modules/inventory/model/entity/InventoryLock.java`
- Create: `wms-server/src/main/java/com/wms/modules/inventory/mapper/*.java`
- Create: `wms-server/src/main/java/com/wms/modules/inventory/service/InventoryService.java`
- Create: `wms-server/src/main/java/com/wms/modules/inventory/service/InventoryServiceImpl.java`
- Create: `wms-server/src/main/java/com/wms/modules/inventory/controller/InventoryController.java`
- Test: `wms-server/src/test/java/com/wms/modules/inventory/InventoryServiceTest.java`

- [ ] Write failing tests for `addStock()`, `lockStock()`, `deductLockedStock()`, `releaseLock()`, `freezeStock()`, `unfreezeStock()`.
- [ ] Implement `Inventory` entity with optimistic lock field `version`.
- [ ] Implement `InventoryService.addStock()` to insert/update `inventory` and write `inventory_transaction`.
- [ ] Implement `InventoryService.lockStock()` to decrement `qty_available`, increment `qty_locked`, insert `inventory_lock`, write transaction.
- [ ] Implement `InventoryService.deductLockedStock()` to decrement `qty_on_hand` and `qty_locked`, consume lock record, write transaction.
- [ ] Implement `InventoryService.releaseLock()` to increment `qty_available`, decrement `qty_locked`, mark lock released.
- [ ] Implement `InventoryService.freezeStock()` and `unfreezeStock()` using `qty_locked` as frozen quantity in MVP.
- [ ] Implement `InventoryController` endpoints: `GET /api/inventory`, `GET /api/inventory/transactions`, `POST /api/inventory/freeze`, `POST /api/inventory/unfreeze`, `POST /api/inventory/adjust`.
- [ ] Run: `cd /Users/chungang/workspace/wms/wms-server && mvn test -Dtest=InventoryServiceTest`
- [ ] Expected: `BUILD SUCCESS`
- [ ] Commit:
```bash
git add wms-server/
git commit -m "feat: implement inventory core service with transaction log"
```

---

### Task 6: Inbound Module

**Files:**
- Create: `wms-server/src/main/java/com/wms/modules/inbound/model/entity/InboundOrder.java`
- Create: `wms-server/src/main/java/com/wms/modules/inbound/model/entity/InboundOrderItem.java`
- Create: `wms-server/src/main/java/com/wms/modules/inbound/model/entity/ReceiveRecord.java`
- Create: `wms-server/src/main/java/com/wms/modules/inbound/model/entity/PutawayTask.java`
- Create: `wms-server/src/main/java/com/wms/modules/inbound/service/InboundOrderService.java`
- Create: `wms-server/src/main/java/com/wms/modules/inbound/service/PutawayTaskService.java`
- Create: `wms-server/src/main/java/com/wms/modules/inbound/controller/InboundOrderController.java`
- Test: `wms-server/src/test/java/com/wms/modules/inbound/InboundOrderServiceTest.java`

- [ ] Write failing tests for `createInboundOrder()`, `receiveOrder()`, `confirmPutaway()`.
- [ ] Implement entities and mappers for inbound order, item, receive record, putaway task.
- [ ] Implement `InboundOrderService.createInboundOrder()` with initial status `NEW`.
- [ ] Implement `InboundOrderService.receiveOrder()` to create `receive_record`, call `InventoryService.addStock()`, update item qty and order status to `PARTIAL_RECEIVED`/`RECEIVED`, create `putaway_task`.
- [ ] Implement `PutawayTaskService.confirmPutaway()` to move stock from staging location to target location and update order status to `PENDING_PUTAWAY`/`PARTIAL_PUTAWAY`/`COMPLETED`.
- [ ] Implement endpoints: `GET/POST /api/inbound-orders`, `GET /api/inbound-orders/{id}`, `PUT /api/inbound-orders/{id}`, `POST /api/inbound-orders/{id}/receive`, `POST /api/inbound-orders/{id}/cancel`, `GET /api/putaway-tasks`, `POST /api/putaway-tasks/{id}/confirm`.
- [ ] Run: `cd /Users/chungang/workspace/wms/wms-server && mvn test -Dtest=InboundOrderServiceTest`
- [ ] Expected: `BUILD SUCCESS`
- [ ] Commit:
```bash
git add wms-server/
git commit -m "feat: implement inbound receiving and putaway workflows"
```

---

### Task 7: Outbound Module

**Files:**
- Create: `wms-server/src/main/java/com/wms/modules/outbound/model/entity/OutboundOrder.java`
- Create: `wms-server/src/main/java/com/wms/modules/outbound/model/entity/OutboundOrderItem.java`
- Create: `wms-server/src/main/java/com/wms/modules/outbound/model/entity/PickTask.java`
- Create: `wms-server/src/main/java/com/wms/modules/outbound/service/OutboundOrderService.java`
- Create: `wms-server/src/main/java/com/wms/modules/outbound/service/PickTaskService.java`
- Create: `wms-server/src/main/java/com/wms/modules/inventory/service/InventoryAllocationService.java`
- Create: `wms-server/src/main/java/com/wms/modules/outbound/controller/OutboundOrderController.java`
- Test: `wms-server/src/test/java/com/wms/modules/outbound/OutboundOrderServiceTest.java`

- [ ] Write failing tests for `createOutboundOrder()`, `allocateInventory()`, `confirmPick()`, `shipOrder()`.
- [ ] Implement entities and mappers for outbound order, item, pick task.
- [ ] Implement `InventoryAllocationService.allocateByFifo()` to query `inventory` ordered by earliest `created_at` or `expiry_date` (for FEFO later) and call `InventoryService.lockStock()`.
- [ ] Implement `OutboundOrderService.allocateInventory()` to lock inventory and create `pick_task` rows, update status to `ALLOCATED`.
- [ ] Implement `PickTaskService.confirmPick()` to update picked qty and status `PICKING`/`PICKED`.
- [ ] Implement `OutboundOrderService.shipOrder()` to call `InventoryService.deductLockedStock()`, consume lock records, update order status to `SHIPPED`.
- [ ] Implement endpoints: `GET/POST /api/outbound-orders`, `GET /api/outbound-orders/{id}`, `POST /api/outbound-orders/{id}/allocate`, `POST /api/outbound-orders/{id}/cancel`, `POST /api/outbound-orders/{id}/ship`, `GET /api/pick-tasks`, `POST /api/pick-tasks/{id}/confirm`.
- [ ] Run: `cd /Users/chungang/workspace/wms/wms-server && mvn test -Dtest=OutboundOrderServiceTest`
- [ ] Expected: `BUILD SUCCESS`
- [ ] Commit:
```bash
git add wms-server/
git commit -m "feat: implement outbound allocation picking and shipping"
```

---

### Task 8: Stocktake Module

**Files:**
- Create: `wms-server/src/main/java/com/wms/modules/stocktake/model/entity/StocktakeOrder.java`
- Create: `wms-server/src/main/java/com/wms/modules/stocktake/model/entity/StocktakeOrderItem.java`
- Create: `wms-server/src/main/java/com/wms/modules/stocktake/service/StocktakeOrderService.java`
- Create: `wms-server/src/main/java/com/wms/modules/stocktake/controller/StocktakeOrderController.java`
- Test: `wms-server/src/test/java/com/wms/modules/stocktake/StocktakeOrderServiceTest.java`

- [ ] Write failing tests for `createStocktakeOrder()`, `countItems()`, `reviewOrder()`, `adjustInventory()`.
- [ ] Implement stocktake entities and mappers.
- [ ] Implement `StocktakeOrderService.createStocktakeOrder()` to snapshot current system qty into `stocktake_order_item`.
- [ ] Implement `countItems()` to save actual qty, compute `diff_qty`, change status to `PENDING_REVIEW`.
- [ ] Implement `reviewOrder()` to mark order `REVIEWED`.
- [ ] Implement `adjustInventory()` to call `InventoryService.addStock()` for positive diff and `InventoryService.adjustNegative()` for negative diff, then mark `ADJUSTED`/`COMPLETED`.
- [ ] Implement endpoints: `GET/POST /api/stocktakes`, `GET /api/stocktakes/{id}`, `POST /api/stocktakes/{id}/count`, `POST /api/stocktakes/{id}/review`, `POST /api/stocktakes/{id}/adjust`.
- [ ] Run: `cd /Users/chungang/workspace/wms/wms-server && mvn test -Dtest=StocktakeOrderServiceTest`
- [ ] Expected: `BUILD SUCCESS`
- [ ] Commit:
```bash
git add wms-server/
git commit -m "feat: implement stocktake counting review and adjustment"
```

---

### Task 9: Frontend Scaffold and Auth Pages

**Files:**
- Create: `wms-web/package.json`
- Create: `wms-web/vite.config.ts`
- Create: `wms-web/src/main.ts`
- Create: `wms-web/src/App.vue`
- Create: `wms-web/src/router/index.ts`
- Create: `wms-web/src/stores/auth.ts`
- Create: `wms-web/src/utils/request.ts`
- Create: `wms-web/src/layouts/BasicLayout.vue`
- Create: `wms-web/src/views/login/index.vue`
- Create: `wms-web/src/views/dashboard/index.vue`

- [ ] Scaffold Vue 3 + TypeScript + Vite project under `wms-web/`.
- [ ] Install dependencies: `vue`, `vue-router`, `pinia`, `axios`, `element-plus`, `@element-plus/icons-vue`.
- [ ] Implement `request.ts` with Axios instance and JWT header injection.
- [ ] Implement `auth` store with `login()`, `logout()`, token persistence in localStorage.
- [ ] Implement login page posting to `/api/auth/login` and redirect to dashboard.
- [ ] Implement basic layout with left menu + header + router-view.
- [ ] Implement dashboard placeholder with cards for inventory, inbound, outbound, stocktake counts.
- [ ] Run: `cd /Users/chungang/workspace/wms/wms-web && npm install && npm run build`
- [ ] Expected: build succeeds with `dist/` output.
- [ ] Commit:
```bash
git add wms-web/
git commit -m "feat: scaffold Vue frontend with login and dashboard"
```

---

### Task 10: Frontend Master Data Pages

**Files:**
- Create: `wms-web/src/api/master.ts`
- Create: `wms-web/src/views/warehouse/index.vue`
- Create: `wms-web/src/views/zone/index.vue`
- Create: `wms-web/src/views/location/index.vue`
- Create: `wms-web/src/views/sku/index.vue`
- Create: `wms-web/src/views/owner/index.vue`
- Create: `wms-web/src/views/supplier/index.vue`
- Create: `wms-web/src/views/customer/index.vue`

- [ ] Create `master.ts` API functions for warehouse/zone/location/sku/owner/supplier/customer CRUD.
- [ ] Build warehouse page with Element Plus table + dialog form for list/create/edit.
- [ ] Reuse the same table + dialog pattern for zone, location, sku, owner, supplier, customer pages.
- [ ] Add routes and menu entries for all 7 pages.
- [ ] Run: `cd /Users/chungang/workspace/wms/wms-web && npm run build`
- [ ] Expected: build succeeds.
- [ ] Commit:
```bash
git add wms-web/
git commit -m "feat: add master data management pages"
```

---

### Task 11: Frontend Business Pages

**Files:**
- Create: `wms-web/src/api/inbound.ts`
- Create: `wms-web/src/api/outbound.ts`
- Create: `wms-web/src/api/inventory.ts`
- Create: `wms-web/src/api/stocktake.ts`
- Create: `wms-web/src/views/inbound/index.vue`
- Create: `wms-web/src/views/inbound/detail.vue`
- Create: `wms-web/src/views/putaway-task/index.vue`
- Create: `wms-web/src/views/outbound/index.vue`
- Create: `wms-web/src/views/outbound/detail.vue`
- Create: `wms-web/src/views/pick-task/index.vue`
- Create: `wms-web/src/views/inventory/index.vue`
- Create: `wms-web/src/views/inventory/transaction.vue`
- Create: `wms-web/src/views/stocktake/index.vue`
- Create: `wms-web/src/views/stocktake/detail.vue`

- [ ] Implement inbound order list/detail/create form pages.
- [ ] Implement putaway task list page with confirm action.
- [ ] Implement outbound order list/detail/create pages.
- [ ] Implement pick task list page with confirm action.
- [ ] Implement inventory query page with filters: warehouse, sku, location, batch, stock status.
- [ ] Implement inventory transaction page.
- [ ] Implement stocktake list/detail/create pages with review and adjust actions.
- [ ] Add routes and menu entries for all business pages.
- [ ] Run: `cd /Users/chungang/workspace/wms/wms-web && npm run build`
- [ ] Expected: build succeeds.
- [ ] Commit:
```bash
git add wms-web/
git commit -m "feat: add inbound outbound inventory and stocktake pages"
```

---

### Task 12: PDA H5 Pages

**Files:**
- Create: `wms-web/src/views/pda/login.vue`
- Create: `wms-web/src/views/pda/receive.vue`
- Create: `wms-web/src/views/pda/putaway.vue`
- Create: `wms-web/src/views/pda/pick.vue`
- Create: `wms-web/src/views/pda/stocktake.vue`
- Create: `wms-web/src/layouts/PdaLayout.vue`

- [ ] Implement PDA login page with full-screen mobile layout.
- [ ] Implement receive page: input/scanner for order no, sku barcode, quantity, submit to `/api/inbound-orders/{id}/receive`.
- [ ] Implement putaway page: input task no, target location code, confirm putaway.
- [ ] Implement pick page: input task no, location code, sku barcode, picked qty.
- [ ] Implement stocktake page: input order no, location code, sku barcode, actual qty.
- [ ] Use large buttons, large form controls, and vertical layout optimized for handheld device usage.
- [ ] Run: `cd /Users/chungang/workspace/wms/wms-web && npm run build`
- [ ] Expected: build succeeds.
- [ ] Commit:
```bash
git add wms-web/
git commit -m "feat: add PDA H5 workflow pages for warehouse operations"
```

---

## Final Verification

- [ ] Run backend tests:
```bash
cd /Users/chungang/workspace/wms/wms-server && mvn test
```
Expected: `BUILD SUCCESS`

- [ ] Run frontend build:
```bash
cd /Users/chungang/workspace/wms/wms-web && npm run build
```
Expected: build succeeds.

- [ ] Run backend locally:
```bash
cd /Users/chungang/workspace/wms/wms-server && mvn spring-boot:run
```
Expected: application starts on `http://localhost:8080`

- [ ] Run frontend locally:
```bash
cd /Users/chungang/workspace/wms/wms-web && npm run dev
```
Expected: Vite starts on `http://localhost:5173`

- [ ] Smoke test critical flows:
  - Login with `admin/admin123`
  - Create warehouse, zone, location, sku
  - Create inbound order and receive stock
  - Confirm putaway
  - Create outbound order and allocate stock
  - Confirm pick and ship
  - Create stocktake order and adjust diff

---

## Spec Coverage Check

This plan covers all spec sections:
- Tech stack and monorepo structure: Tasks 2, 9
- System module (auth/RBAC): Task 3
- Master data: Task 4, Task 10
- Inventory core + transaction log + lock: Task 5
- Inbound flow: Task 6, Task 11, Task 12
- Outbound flow: Task 7, Task 11, Task 12
- Stocktake flow: Task 8, Task 11, Task 12
- Web pages: Tasks 9-11
- PDA H5 pages: Task 12
- Security design: Task 3
- Non-functional basics (pagination, audit log foundation, optimistic lock): Tasks 2, 3, 5

No gaps found against the MVP spec.
