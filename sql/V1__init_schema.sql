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
