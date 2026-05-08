package com.wms.modules.outbound.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.wms.common.exception.BusinessException;
import com.wms.modules.inventory.model.entity.Inventory;
import com.wms.modules.inventory.mapper.InventoryMapper;
import com.wms.modules.inventory.service.InventoryService;
import com.wms.modules.outbound.mapper.OutboundOrderItemMapper;
import com.wms.modules.outbound.mapper.OutboundOrderMapper;
import com.wms.modules.outbound.mapper.PickTaskMapper;
import com.wms.modules.outbound.model.entity.OutboundOrder;
import com.wms.modules.outbound.model.entity.OutboundOrderItem;
import com.wms.modules.outbound.model.entity.PickTask;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

@Service
@RequiredArgsConstructor
public class OutboundOrderServiceImpl implements OutboundOrderService {

    private final OutboundOrderMapper outboundOrderMapper;
    private final OutboundOrderItemMapper outboundOrderItemMapper;
    private final PickTaskMapper pickTaskMapper;
    private final InventoryMapper inventoryMapper;
    private final InventoryService inventoryService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void createOrder(OutboundOrder order, List<OutboundOrderItem> items) {
        // Generate orderNo: OUT + yyyyMMddHHmmss + 4-digit random
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        String random = String.format("%04d", ThreadLocalRandom.current().nextInt(10000));
        order.setOrderNo("OUT" + timestamp + random);
        order.setStatus("NEW");
        order.setDeleted(0);
        outboundOrderMapper.insert(order);

        for (OutboundOrderItem item : items) {
            item.setOrderId(order.getId());
            item.setStatus("NEW");
            item.setAllocatedQty(BigDecimal.ZERO);
            item.setPickedQty(BigDecimal.ZERO);
            outboundOrderItemMapper.insert(item);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void allocateInventory(Long orderId) {
        OutboundOrder order = outboundOrderMapper.selectById(orderId);
        if (order == null) {
            throw new BusinessException(404, "Outbound order not found");
        }
        if (!"NEW".equals(order.getStatus())) {
            throw new BusinessException(400, "Order can only be allocated when status is NEW");
        }

        List<OutboundOrderItem> items = outboundOrderItemMapper.selectList(
                new LambdaQueryWrapper<OutboundOrderItem>()
                        .eq(OutboundOrderItem::getOrderId, orderId)
        );

        for (OutboundOrderItem item : items) {
            BigDecimal remainingQty = item.getRequiredQty().subtract(item.getAllocatedQty());
            if (remainingQty.compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }

            // Query available inventory by warehouseId + skuId, FIFO order
            LambdaQueryWrapper<Inventory> invQuery = new LambdaQueryWrapper<Inventory>()
                    .eq(Inventory::getWarehouseId, order.getWarehouseId())
                    .eq(Inventory::getSkuId, item.getSkuId())
                    .gt(Inventory::getQtyAvailable, BigDecimal.ZERO)
                    .orderByAsc(Inventory::getCreatedAt);

            List<Inventory> inventories = inventoryMapper.selectList(invQuery);

            BigDecimal allocated = BigDecimal.ZERO;
            for (Inventory inv : inventories) {
                if (remainingQty.compareTo(BigDecimal.ZERO) <= 0) {
                    break;
                }

                BigDecimal lockQty = inv.getQtyAvailable().min(remainingQty);
                inventoryService.lockStock(inv.getId(), lockQty, "OUTBOUND", order.getOrderNo());

                // Create pick task
                PickTask task = new PickTask();
                task.setOrderId(orderId);
                task.setOrderItemId(item.getId());
                task.setSkuId(item.getSkuId());
                task.setLocationId(inv.getLocationId());
                task.setBatchNo(inv.getBatchNo());
                task.setRequiredQty(lockQty);
                task.setPickedQty(BigDecimal.ZERO);
                task.setStatus("PENDING");
                pickTaskMapper.insert(task);

                allocated = allocated.add(lockQty);
                remainingQty = remainingQty.subtract(lockQty);
            }

            item.setAllocatedQty(item.getAllocatedQty().add(allocated));
            item.setStatus("ALLOCATED");
            outboundOrderItemMapper.updateById(item);
        }

        order.setStatus("ALLOCATED");
        outboundOrderMapper.updateById(order);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void confirmPick(Long taskId, BigDecimal pickedQty, Long operatorId) {
        PickTask task = pickTaskMapper.selectById(taskId);
        if (task == null) {
            throw new BusinessException(404, "Pick task not found");
        }
        if ("COMPLETED".equals(task.getStatus())) {
            throw new BusinessException(400, "Pick task already completed");
        }

        task.setPickedQty(pickedQty);
        task.setStatus("COMPLETED");
        task.setOperatorId(operatorId);
        task.setCompletedAt(LocalDateTime.now());
        pickTaskMapper.updateById(task);

        // Update order item pickedQty
        OutboundOrderItem item = outboundOrderItemMapper.selectById(task.getOrderItemId());
        BigDecimal totalPicked = item.getPickedQty().add(pickedQty);
        item.setPickedQty(totalPicked);
        outboundOrderItemMapper.updateById(item);

        // Check if all tasks for the order are completed
        Long count = pickTaskMapper.selectCount(
                new LambdaQueryWrapper<PickTask>()
                        .eq(PickTask::getOrderId, task.getOrderId())
                        .ne(PickTask::getStatus, "COMPLETED")
        );
        if (count == 0) {
            OutboundOrder order = outboundOrderMapper.selectById(task.getOrderId());
            order.setStatus("PICKED");
            outboundOrderMapper.updateById(order);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void shipOrder(Long orderId) {
        OutboundOrder order = outboundOrderMapper.selectById(orderId);
        if (order == null) {
            throw new BusinessException(404, "Outbound order not found");
        }
        if (!"PICKED".equals(order.getStatus())) {
            throw new BusinessException(400, "Order can only be shipped when status is PICKED");
        }

        // Deduct locked stock for each completed pick task
        List<PickTask> tasks = pickTaskMapper.selectList(
                new LambdaQueryWrapper<PickTask>()
                        .eq(PickTask::getOrderId, orderId)
                        .eq(PickTask::getStatus, "COMPLETED")
        );

        for (PickTask task : tasks) {
            // Find the inventory record for deduction
            LambdaQueryWrapper<Inventory> invQuery = new LambdaQueryWrapper<Inventory>()
                    .eq(Inventory::getWarehouseId, order.getWarehouseId())
                    .eq(Inventory::getSkuId, task.getSkuId())
                    .eq(Inventory::getLocationId, task.getLocationId());
            if (task.getBatchNo() != null) {
                invQuery.eq(Inventory::getBatchNo, task.getBatchNo());
            }
            Inventory inv = inventoryMapper.selectOne(invQuery);
            if (inv != null) {
                inventoryService.deductLockedStock(inv.getId(), task.getPickedQty(), "OUTBOUND", order.getOrderNo());
            }
        }

        order.setStatus("SHIPPED");
        outboundOrderMapper.updateById(order);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancelOrder(Long orderId) {
        OutboundOrder order = outboundOrderMapper.selectById(orderId);
        if (order == null) {
            throw new BusinessException(404, "Outbound order not found");
        }
        if (!"NEW".equals(order.getStatus()) && !"ALLOCATED".equals(order.getStatus())) {
            throw new BusinessException(400, "Order can only be cancelled when status is NEW or ALLOCATED");
        }

        // If ALLOCATED, release all locks
        if ("ALLOCATED".equals(order.getStatus())) {
            List<PickTask> tasks = pickTaskMapper.selectList(
                    new LambdaQueryWrapper<PickTask>()
                            .eq(PickTask::getOrderId, orderId)
                            .eq(PickTask::getStatus, "PENDING")
            );

            for (PickTask task : tasks) {
                LambdaQueryWrapper<Inventory> invQuery = new LambdaQueryWrapper<Inventory>()
                        .eq(Inventory::getWarehouseId, order.getWarehouseId())
                        .eq(Inventory::getSkuId, task.getSkuId())
                        .eq(Inventory::getLocationId, task.getLocationId());
                if (task.getBatchNo() != null) {
                    invQuery.eq(Inventory::getBatchNo, task.getBatchNo());
                }
                Inventory inv = inventoryMapper.selectOne(invQuery);
                if (inv != null) {
                    inventoryService.releaseLock(inv.getId(), task.getRequiredQty(), "OUTBOUND", order.getOrderNo());
                }

                task.setStatus("CANCELLED");
                pickTaskMapper.updateById(task);
            }
        }

        order.setStatus("CANCELLED");
        outboundOrderMapper.updateById(order);
    }

    @Override
    public Map<String, Object> getOrderDetail(Long orderId) {
        OutboundOrder order = outboundOrderMapper.selectById(orderId);
        if (order == null) {
            throw new BusinessException(404, "Outbound order not found");
        }

        List<OutboundOrderItem> items = outboundOrderItemMapper.selectList(
                new LambdaQueryWrapper<OutboundOrderItem>()
                        .eq(OutboundOrderItem::getOrderId, orderId)
        );

        Map<String, Object> detail = new HashMap<>();
        detail.put("order", order);
        detail.put("items", items);
        return detail;
    }
}
