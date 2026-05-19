package com.wms.inventory.infrastructure.persistence;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.wms.inventory.domain.model.*;
import com.wms.inventory.domain.repository.*;
import com.wms.inventory.infrastructure.persistence.mapper.*;
import com.wms.inventory.infrastructure.persistence.po.*;
import com.wms.shared.exception.BusinessException;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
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
    public List<Inventory> findByWarehouseAndLocation(Long warehouseId, Long locationId) {
        List<InventoryPO> list = inventoryMapper.selectList(
            new LambdaQueryWrapper<InventoryPO>()
                .eq(InventoryPO::getWarehouseId, warehouseId)
                .eq(InventoryPO::getLocationId, locationId));
        return list.stream().map(this::toDomain).toList();
    }

    @Override
    public Optional<Inventory> findByWarehouseSkuLocationBatch(Long warehouseId, Long skuId,
                                                                Long locationId, String batchNo) {
        LambdaQueryWrapper<InventoryPO> wrapper = new LambdaQueryWrapper<InventoryPO>()
            .eq(InventoryPO::getWarehouseId, warehouseId)
            .eq(InventoryPO::getSkuId, skuId)
            .eq(InventoryPO::getLocationId, locationId);
        if (batchNo != null) {
            wrapper.eq(InventoryPO::getBatchNo, batchNo);
        } else {
            wrapper.isNull(InventoryPO::getBatchNo);
        }
        InventoryPO po = inventoryMapper.selectOne(wrapper);
        return Optional.ofNullable(po).map(this::toDomain);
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
        List<InventoryTransaction> records = result.getRecords().stream().map(this::toTxDomain).toList();
        return new TransactionPage(records, result.getTotal());
    }

    // ======== Mapping ========

    private Inventory toDomain(InventoryPO po) {
        return Inventory.reconstitute(
            po.getId(), po.getWarehouseId(), po.getOwnerId(), po.getSkuId(),
            po.getLocationId(), po.getBatchNo(),
            StockStatus.valueOf(po.getStockStatus()),
            Quantity.of(po.getQtyOnHand()),
            Quantity.of(po.getQtyAvailable()),
            Quantity.of(po.getQtyLocked()),
            Quantity.of(po.getQtyInTransit() != null ? po.getQtyInTransit() : BigDecimal.ZERO),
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

    private InventoryTransaction toTxDomain(InventoryTransactionPO po) {
        Inventory stub = Inventory.reconstitute(null, po.getWarehouseId(), po.getOwnerId(),
            po.getSkuId(), po.getLocationId(), po.getBatchNo(), StockStatus.QUALIFIED,
            Quantity.ZERO, Quantity.ZERO, Quantity.ZERO, Quantity.ZERO, 0);
        InventoryTransaction tx = InventoryTransaction.record(stub, po.getBizType(), po.getBizNo(),
            po.getChangeQty(), po.getBeforeQty(), po.getAfterQty(), po.getOperatorId(), po.getRemark());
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
