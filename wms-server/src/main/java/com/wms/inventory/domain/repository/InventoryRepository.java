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

    List<Inventory> findByWarehouseAndLocation(Long warehouseId, Long locationId);

    Optional<Inventory> findByWarehouseSkuLocationBatch(Long warehouseId, Long skuId, Long locationId, String batchNo);

    Inventory save(Inventory inventory);

    void saveLock(InventoryLock lock);

    Optional<InventoryLock> findActiveLock(Long inventoryId, String bizType, String bizNo);

    void updateLock(InventoryLock lock);

    void saveTransaction(InventoryTransaction transaction);

    InventoryPage findByCondition(InventoryQueryCondition condition, int page, int size);

    TransactionPage findTransactions(TransactionQueryCondition condition, int page, int size);
}
