package com.wms.modules.inventory.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.wms.shared.exception.BusinessException;
import com.wms.modules.inventory.mapper.InventoryLockMapper;
import com.wms.modules.inventory.mapper.InventoryMapper;
import com.wms.modules.inventory.mapper.InventoryTransactionMapper;
import com.wms.modules.inventory.model.entity.Inventory;
import com.wms.modules.inventory.model.entity.InventoryLock;
import com.wms.modules.inventory.model.entity.InventoryTransaction;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class InventoryServiceImpl implements InventoryService {

    private final InventoryMapper inventoryMapper;
    private final InventoryTransactionMapper transactionMapper;
    private final InventoryLockMapper lockMapper;

    @Override
    @Transactional
    public void addStock(Long warehouseId, Long ownerId, Long skuId, Long locationId,
                         String batchNo, BigDecimal qty, String bizType, String bizNo, Long operatorId) {
        // Find existing inventory by unique key
        Inventory inventory = inventoryMapper.selectOne(
                new LambdaQueryWrapper<Inventory>()
                        .eq(Inventory::getWarehouseId, warehouseId)
                        .eq(Inventory::getSkuId, skuId)
                        .eq(Inventory::getLocationId, locationId)
                        .eq(Inventory::getBatchNo, batchNo)
                        .eq(Inventory::getStockStatus, "QUALIFIED")
        );

        BigDecimal beforeQty;
        BigDecimal afterQty;

        if (inventory != null) {
            beforeQty = inventory.getQtyOnHand();
            inventory.setQtyOnHand(inventory.getQtyOnHand().add(qty));
            inventory.setQtyAvailable(inventory.getQtyAvailable().add(qty));
            inventory.setUpdatedAt(LocalDateTime.now());
            boolean updated = inventoryMapper.updateById(inventory) > 0;
            if (!updated) {
                throw new BusinessException(409, "库存并发冲突，请重试");
            }
            afterQty = inventory.getQtyOnHand();
        } else {
            inventory = new Inventory();
            inventory.setWarehouseId(warehouseId);
            inventory.setOwnerId(ownerId);
            inventory.setSkuId(skuId);
            inventory.setLocationId(locationId);
            inventory.setBatchNo(batchNo);
            inventory.setStockStatus("QUALIFIED");
            inventory.setQtyOnHand(qty);
            inventory.setQtyAvailable(qty);
            inventory.setQtyLocked(BigDecimal.ZERO);
            inventory.setQtyInTransit(BigDecimal.ZERO);
            inventory.setVersion(0);
            inventory.setCreatedAt(LocalDateTime.now());
            inventory.setUpdatedAt(LocalDateTime.now());
            inventoryMapper.insert(inventory);
            beforeQty = BigDecimal.ZERO;
            afterQty = qty;
        }

        // Write transaction record
        saveTransaction(inventory, bizType, bizNo, qty, beforeQty, afterQty, operatorId, null);
    }

    @Override
    @Transactional
    public void lockStock(Long inventoryId, BigDecimal qty, String bizType, String bizNo) {
        Inventory inventory = getInventoryById(inventoryId);
        BigDecimal beforeQty = inventory.getQtyOnHand();

        if (inventory.getQtyAvailable().compareTo(qty) < 0) {
            throw new BusinessException(400, "可用库存不足，无法锁定");
        }

        inventory.setQtyAvailable(inventory.getQtyAvailable().subtract(qty));
        inventory.setQtyLocked(inventory.getQtyLocked().add(qty));
        inventory.setUpdatedAt(LocalDateTime.now());
        boolean updated = inventoryMapper.updateById(inventory) > 0;
        if (!updated) {
            throw new BusinessException(409, "库存并发冲突，请重试");
        }

        // Insert inventory_lock record
        InventoryLock lock = new InventoryLock();
        lock.setInventoryId(inventoryId);
        lock.setBizType(bizType);
        lock.setBizNo(bizNo);
        lock.setLockedQty(qty);
        lock.setStatus("LOCKED");
        lock.setCreatedAt(LocalDateTime.now());
        lock.setUpdatedAt(LocalDateTime.now());
        lockMapper.insert(lock);

        // Write transaction (qtyOnHand doesn't change on lock, but we record the operation)
        saveTransaction(inventory, bizType, bizNo, qty.negate(), beforeQty, beforeQty, null, null);
    }

    @Override
    @Transactional
    public void deductLockedStock(Long inventoryId, BigDecimal qty, String bizType, String bizNo) {
        Inventory inventory = getInventoryById(inventoryId);
        BigDecimal beforeQty = inventory.getQtyOnHand();

        inventory.setQtyOnHand(inventory.getQtyOnHand().subtract(qty));
        inventory.setQtyLocked(inventory.getQtyLocked().subtract(qty));
        inventory.setUpdatedAt(LocalDateTime.now());
        boolean updated = inventoryMapper.updateById(inventory) > 0;
        if (!updated) {
            throw new BusinessException(409, "库存并发冲突，请重试");
        }

        BigDecimal afterQty = inventory.getQtyOnHand();

        // Mark lock as CONSUMED
        InventoryLock lock = lockMapper.selectOne(
                new LambdaQueryWrapper<InventoryLock>()
                        .eq(InventoryLock::getInventoryId, inventoryId)
                        .eq(InventoryLock::getBizType, bizType)
                        .eq(InventoryLock::getBizNo, bizNo)
                        .eq(InventoryLock::getStatus, "LOCKED")
        );
        if (lock != null) {
            lock.setStatus("CONSUMED");
            lock.setUpdatedAt(LocalDateTime.now());
            lockMapper.updateById(lock);
        }

        saveTransaction(inventory, bizType, bizNo, qty.negate(), beforeQty, afterQty, null, null);
    }

    @Override
    @Transactional
    public void releaseLock(Long inventoryId, BigDecimal qty, String bizType, String bizNo) {
        Inventory inventory = getInventoryById(inventoryId);
        BigDecimal beforeQty = inventory.getQtyOnHand();

        inventory.setQtyAvailable(inventory.getQtyAvailable().add(qty));
        inventory.setQtyLocked(inventory.getQtyLocked().subtract(qty));
        inventory.setUpdatedAt(LocalDateTime.now());
        boolean updated = inventoryMapper.updateById(inventory) > 0;
        if (!updated) {
            throw new BusinessException(409, "库存并发冲突，请重试");
        }

        // Mark lock as RELEASED
        InventoryLock lock = lockMapper.selectOne(
                new LambdaQueryWrapper<InventoryLock>()
                        .eq(InventoryLock::getInventoryId, inventoryId)
                        .eq(InventoryLock::getBizType, bizType)
                        .eq(InventoryLock::getBizNo, bizNo)
                        .eq(InventoryLock::getStatus, "LOCKED")
        );
        if (lock != null) {
            lock.setStatus("RELEASED");
            lock.setUpdatedAt(LocalDateTime.now());
            lockMapper.updateById(lock);
        }

        saveTransaction(inventory, bizType, bizNo, qty, beforeQty, beforeQty, null, null);
    }

    @Override
    @Transactional
    public void freezeStock(Long inventoryId, BigDecimal qty, String bizType, String bizNo) {
        Inventory inventory = getInventoryById(inventoryId);
        BigDecimal beforeQty = inventory.getQtyOnHand();

        if (inventory.getQtyAvailable().compareTo(qty) < 0) {
            throw new BusinessException(400, "可用库存不足，无法冻结");
        }

        inventory.setQtyAvailable(inventory.getQtyAvailable().subtract(qty));
        inventory.setQtyLocked(inventory.getQtyLocked().add(qty));
        inventory.setUpdatedAt(LocalDateTime.now());
        boolean updated = inventoryMapper.updateById(inventory) > 0;
        if (!updated) {
            throw new BusinessException(409, "库存并发冲突，请重试");
        }

        saveTransaction(inventory, "FREEZE", bizNo, qty.negate(), beforeQty, beforeQty, null, null);
    }

    @Override
    @Transactional
    public void unfreezeStock(Long inventoryId, BigDecimal qty, String bizType, String bizNo) {
        Inventory inventory = getInventoryById(inventoryId);
        BigDecimal beforeQty = inventory.getQtyOnHand();

        inventory.setQtyAvailable(inventory.getQtyAvailable().add(qty));
        inventory.setQtyLocked(inventory.getQtyLocked().subtract(qty));
        inventory.setUpdatedAt(LocalDateTime.now());
        boolean updated = inventoryMapper.updateById(inventory) > 0;
        if (!updated) {
            throw new BusinessException(409, "库存并发冲突，请重试");
        }

        saveTransaction(inventory, "UNFREEZE", bizNo, qty, beforeQty, beforeQty, null, null);
    }

    @Override
    @Transactional
    public void adjustStock(Long inventoryId, BigDecimal adjustQty, String bizNo, Long operatorId) {
        Inventory inventory = getInventoryById(inventoryId);
        BigDecimal beforeQty = inventory.getQtyOnHand();

        inventory.setQtyOnHand(inventory.getQtyOnHand().add(adjustQty));
        inventory.setQtyAvailable(inventory.getQtyAvailable().add(adjustQty));
        inventory.setUpdatedAt(LocalDateTime.now());
        boolean updated = inventoryMapper.updateById(inventory) > 0;
        if (!updated) {
            throw new BusinessException(409, "库存并发冲突，请重试");
        }

        BigDecimal afterQty = inventory.getQtyOnHand();
        saveTransaction(inventory, "STOCKTAKE_ADJUST", bizNo, adjustQty, beforeQty, afterQty, operatorId, null);
    }

    private Inventory getInventoryById(Long inventoryId) {
        Inventory inventory = inventoryMapper.selectById(inventoryId);
        if (inventory == null) {
            throw new BusinessException(404, "库存记录不存在");
        }
        return inventory;
    }

    private void saveTransaction(Inventory inventory, String bizType, String bizNo,
                                 BigDecimal changeQty, BigDecimal beforeQty, BigDecimal afterQty,
                                 Long operatorId, String remark) {
        InventoryTransaction transaction = new InventoryTransaction();
        transaction.setBizType(bizType);
        transaction.setBizNo(bizNo);
        transaction.setWarehouseId(inventory.getWarehouseId());
        transaction.setOwnerId(inventory.getOwnerId());
        transaction.setSkuId(inventory.getSkuId());
        transaction.setLocationId(inventory.getLocationId());
        transaction.setBatchNo(inventory.getBatchNo());
        transaction.setSerialNo(inventory.getSerialNo());
        transaction.setChangeQty(changeQty);
        transaction.setBeforeQty(beforeQty);
        transaction.setAfterQty(afterQty);
        transaction.setOperatorId(operatorId);
        transaction.setOperateTime(LocalDateTime.now());
        transaction.setRemark(remark);
        transaction.setCreatedAt(LocalDateTime.now());
        transactionMapper.insert(transaction);
    }
}
