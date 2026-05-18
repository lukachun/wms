package com.wms.inventory.domain.repository;

public record InventoryQueryCondition(
    Long warehouseId,
    Long skuId,
    Long locationId,
    String batchNo,
    String stockStatus
) {}
