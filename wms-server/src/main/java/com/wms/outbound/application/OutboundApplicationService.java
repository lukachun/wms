package com.wms.outbound.application;

import com.wms.inventory.application.InventoryApplicationService;
import com.wms.inventory.application.dto.*;
import com.wms.outbound.application.dto.CreateOutboundOrderCommand;
import com.wms.outbound.application.dto.OutboundItemLine;
import com.wms.outbound.domain.model.*;
import com.wms.outbound.domain.repository.*;
import com.wms.shared.exception.BusinessException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@Transactional
public class OutboundApplicationService {

    private final OutboundOrderRepository outboundOrderRepository;
    private final PickTaskRepository pickTaskRepository;
    private final InventoryApplicationService inventoryAppService;

    public OutboundApplicationService(OutboundOrderRepository outboundOrderRepository,
                                       PickTaskRepository pickTaskRepository,
                                       InventoryApplicationService inventoryAppService) {
        this.outboundOrderRepository = outboundOrderRepository;
        this.pickTaskRepository = pickTaskRepository;
        this.inventoryAppService = inventoryAppService;
    }

    public void createOrder(CreateOutboundOrderCommand cmd) {
        List<OutboundOrderItem> items = cmd.items().stream()
            .map(line -> OutboundOrderItem.create(line.skuId(), line.requiredQty(), line.batchNo()))
            .toList();

        OutboundOrder order = OutboundOrder.create(
            cmd.bizType(), cmd.warehouseId(), cmd.ownerId(), cmd.customerId(), cmd.remark(), items);

        outboundOrderRepository.save(order);
    }

    public void allocateInventory(Long orderId) {
        OutboundOrder order = getOrderOrThrow(orderId);
        order.assertCanAllocate();

        for (OutboundOrderItem item : order.getItems()) {
            BigDecimal remainingQty = item.getRemainingToAllocate();
            if (remainingQty.compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }

            // FIFO: inventory sorted by createdAt
            List<InventoryView> inventories = inventoryAppService.findAvailableByWarehouseAndSku(
                order.getWarehouseId(), item.getSkuId());

            for (InventoryView inv : inventories) {
                if (remainingQty.compareTo(BigDecimal.ZERO) <= 0) {
                    break;
                }

                BigDecimal lockQty = inv.qtyAvailable().min(remainingQty);
                inventoryAppService.lockStock(new LockStockCommand(
                    inv.id(), lockQty, "OUTBOUND", order.getOrderNo()));

                // Create pick task
                PickTask task = PickTask.create(
                    order.getId(), item.getId(), item.getSkuId(),
                    inv.locationId(), inv.batchNo(), lockQty);
                pickTaskRepository.save(task);

                item.addAllocated(lockQty);
                remainingQty = remainingQty.subtract(lockQty);
            }
        }

        order.markAllocated();
        outboundOrderRepository.save(order);
    }

    public void confirmPick(Long taskId, BigDecimal pickedQty, Long operatorId) {
        PickTask task = pickTaskRepository.findById(taskId)
            .orElseThrow(() -> new BusinessException(404, "Pick task not found"));

        task.confirm(pickedQty, operatorId);
        pickTaskRepository.save(task);

        // Update order item pickedQty
        OutboundOrder order = getOrderOrThrow(task.getOrderId());
        for (OutboundOrderItem item : order.getItems()) {
            if (item.getId().equals(task.getOrderItemId())) {
                item.addPicked(pickedQty);
                break;
            }
        }

        // Check if all tasks for the order are completed
        long pendingCount = pickTaskRepository.countByOrderIdAndStatusNot(
            task.getOrderId(), PickTaskStatus.COMPLETED.name());
        if (pendingCount == 0) {
            order.markPicked();
        }

        outboundOrderRepository.save(order);
    }

    public void shipOrder(Long orderId) {
        OutboundOrder order = getOrderOrThrow(orderId);
        order.ship(); // validates status is PICKED

        // Deduct locked stock for each completed pick task
        List<PickTask> completedTasks = pickTaskRepository.findByOrderIdAndStatus(
            orderId, PickTaskStatus.COMPLETED.name());

        for (PickTask task : completedTasks) {
            InventoryView inv = inventoryAppService.findByWarehouseSkuLocationBatch(
                order.getWarehouseId(), task.getSkuId(), task.getLocationId(), task.getBatchNo());
            if (inv != null) {
                inventoryAppService.deductLockedStock(new DeductStockCommand(
                    inv.id(), task.getPickedQty(), "OUTBOUND", order.getOrderNo()));
            }
        }

        outboundOrderRepository.save(order);
    }

    public void cancelOrder(Long orderId) {
        OutboundOrder order = getOrderOrThrow(orderId);

        // If ALLOCATED, release all locks and cancel pending tasks
        if (order.isAllocated()) {
            List<PickTask> pendingTasks = pickTaskRepository.findByOrderIdAndStatus(
                orderId, PickTaskStatus.PENDING.name());

            for (PickTask task : pendingTasks) {
                InventoryView inv = inventoryAppService.findByWarehouseSkuLocationBatch(
                    order.getWarehouseId(), task.getSkuId(), task.getLocationId(), task.getBatchNo());
                if (inv != null) {
                    inventoryAppService.releaseLock(new ReleaseStockCommand(
                        inv.id(), task.getRequiredQty(), "OUTBOUND", order.getOrderNo()));
                }
                task.cancel();
                pickTaskRepository.save(task);
            }
        }

        order.cancel(); // validates status is NEW or ALLOCATED
        outboundOrderRepository.save(order);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getOrderDetail(Long orderId) {
        OutboundOrder order = getOrderOrThrow(orderId);

        Map<String, Object> orderMap = new HashMap<>();
        orderMap.put("id", order.getId());
        orderMap.put("orderNo", order.getOrderNo());
        orderMap.put("bizType", order.getBizType());
        orderMap.put("warehouseId", order.getWarehouseId());
        orderMap.put("ownerId", order.getOwnerId());
        orderMap.put("customerId", order.getCustomerId());
        orderMap.put("status", order.getStatus().name());
        orderMap.put("remark", order.getRemark());
        orderMap.put("createdAt", order.getCreatedAt());
        orderMap.put("updatedAt", order.getUpdatedAt());

        List<Map<String, Object>> itemMaps = order.getItems().stream().map(item -> {
            Map<String, Object> m = new HashMap<>();
            m.put("id", item.getId());
            m.put("orderId", item.getOrderId());
            m.put("skuId", item.getSkuId());
            m.put("requiredQty", item.getRequiredQty());
            m.put("allocatedQty", item.getAllocatedQty());
            m.put("pickedQty", item.getPickedQty());
            m.put("batchNo", item.getBatchNo());
            m.put("status", item.getStatus());
            return m;
        }).toList();

        Map<String, Object> detail = new HashMap<>();
        detail.put("order", orderMap);
        detail.put("items", itemMaps);
        return detail;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> listOrders(String orderNo, String status, Long warehouseId, int page, int size) {
        OutboundOrderPage result = outboundOrderRepository.findByCondition(orderNo, status, warehouseId, page, size);

        List<Map<String, Object>> records = result.records().stream().map(order -> {
            Map<String, Object> m = new HashMap<>();
            m.put("id", order.getId());
            m.put("orderNo", order.getOrderNo());
            m.put("bizType", order.getBizType());
            m.put("warehouseId", order.getWarehouseId());
            m.put("ownerId", order.getOwnerId());
            m.put("customerId", order.getCustomerId());
            m.put("status", order.getStatus().name());
            m.put("remark", order.getRemark());
            m.put("createdAt", order.getCreatedAt());
            m.put("updatedAt", order.getUpdatedAt());
            return m;
        }).toList();

        Map<String, Object> data = new HashMap<>();
        data.put("records", records);
        data.put("total", result.total());
        return data;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> listPickTasks(String status, Long orderId, int page, int size) {
        PickTaskPage result = pickTaskRepository.findByCondition(status, orderId, page, size);

        List<Map<String, Object>> records = result.records().stream().map(task -> {
            Map<String, Object> m = new HashMap<>();
            m.put("id", task.getId());
            m.put("orderId", task.getOrderId());
            m.put("orderItemId", task.getOrderItemId());
            m.put("skuId", task.getSkuId());
            m.put("locationId", task.getLocationId());
            m.put("batchNo", task.getBatchNo());
            m.put("requiredQty", task.getRequiredQty());
            m.put("pickedQty", task.getPickedQty());
            m.put("status", task.getStatus().name());
            m.put("operatorId", task.getOperatorId());
            m.put("completedAt", task.getCompletedAt());
            m.put("createdAt", task.getCreatedAt());
            m.put("updatedAt", task.getUpdatedAt());
            return m;
        }).toList();

        Map<String, Object> data = new HashMap<>();
        data.put("records", records);
        data.put("total", result.total());
        return data;
    }

    private OutboundOrder getOrderOrThrow(Long orderId) {
        return outboundOrderRepository.findById(orderId)
            .orElseThrow(() -> new BusinessException(404, "Outbound order not found"));
    }
}
