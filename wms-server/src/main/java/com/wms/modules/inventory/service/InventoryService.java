package com.wms.modules.inventory.service;

import java.math.BigDecimal;

public interface InventoryService {

    void addStock(Long warehouseId, Long ownerId, Long skuId, Long locationId,
                  String batchNo, BigDecimal qty, String bizType, String bizNo, Long operatorId);

    void lockStock(Long inventoryId, BigDecimal qty, String bizType, String bizNo);

    void deductLockedStock(Long inventoryId, BigDecimal qty, String bizType, String bizNo);

    void releaseLock(Long inventoryId, BigDecimal qty, String bizType, String bizNo);

    void freezeStock(Long inventoryId, BigDecimal qty, String bizType, String bizNo);

    void unfreezeStock(Long inventoryId, BigDecimal qty, String bizType, String bizNo);

    void adjustStock(Long inventoryId, BigDecimal adjustQty, String bizNo, Long operatorId);
}
