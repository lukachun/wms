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

    @Transactional(readOnly = true)
    public List<InventoryView> findAvailableByWarehouseAndSku(Long warehouseId, Long skuId) {
        return inventoryRepository.findAvailableByWarehouseAndSku(warehouseId, skuId)
            .stream().map(InventoryView::from).toList();
    }

    @Transactional(readOnly = true)
    public List<InventoryView> findByWarehouseAndLocation(Long warehouseId, Long locationId) {
        return inventoryRepository.findByWarehouseAndLocation(warehouseId, locationId)
            .stream().map(InventoryView::from).toList();
    }

    @Transactional(readOnly = true)
    public InventoryView findByWarehouseSkuLocationBatch(Long warehouseId, Long skuId,
                                                         Long locationId, String batchNo) {
        return inventoryRepository.findByWarehouseSkuLocationBatch(warehouseId, skuId, locationId, batchNo)
            .map(InventoryView::from).orElse(null);
    }

    @Transactional(readOnly = true)
    public InventoryView findById(Long id) {
        Inventory inv = getInventoryOrThrow(id);
        return InventoryView.from(inv);
    }

    @Transactional(readOnly = true)
    public PageResult<InventoryView> listInventory(Long warehouseId, Long skuId, Long locationId,
                                                    String batchNo, String stockStatus, int page, int size) {
        InventoryQueryCondition condition = new InventoryQueryCondition(warehouseId, skuId, locationId, batchNo, stockStatus);
        InventoryPage result = inventoryRepository.findByCondition(condition, page, size);
        List<InventoryView> views = result.records().stream().map(InventoryView::from).toList();
        return new PageResult<>(views, result.total());
    }

    @Transactional(readOnly = true)
    public PageResult<InventoryTransactionView> listTransactions(Long skuId, String bizType, int page, int size) {
        TransactionQueryCondition condition = new TransactionQueryCondition(skuId, bizType);
        TransactionPage result = inventoryRepository.findTransactions(condition, page, size);
        List<InventoryTransactionView> views = result.records().stream().map(InventoryTransactionView::from).toList();
        return new PageResult<>(views, result.total());
    }

    private Inventory getInventoryOrThrow(Long inventoryId) {
        return inventoryRepository.findById(inventoryId)
            .orElseThrow(() -> new BusinessException(404, "库存记录不存在"));
    }
}
