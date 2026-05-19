package com.wms.inbound.application;

import com.wms.inbound.application.dto.CreateOrderCommand;
import com.wms.inbound.application.dto.CreatePutawayTaskCommand;
import com.wms.inbound.application.dto.ItemLine;
import com.wms.inbound.application.dto.ReceiveCommand;
import com.wms.inbound.domain.model.*;
import com.wms.inbound.domain.repository.*;
import com.wms.inventory.application.InventoryApplicationService;
import com.wms.inventory.application.dto.AddStockCommand;
import com.wms.shared.exception.BusinessException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Service
@Transactional
public class InboundApplicationService {

    private final InboundOrderRepository orderRepository;
    private final PutawayTaskRepository putawayTaskRepository;
    private final InventoryApplicationService inventoryAppService;

    public InboundApplicationService(InboundOrderRepository orderRepository,
                                     PutawayTaskRepository putawayTaskRepository,
                                     InventoryApplicationService inventoryAppService) {
        this.orderRepository = orderRepository;
        this.putawayTaskRepository = putawayTaskRepository;
        this.inventoryAppService = inventoryAppService;
    }

    public void createOrder(CreateOrderCommand cmd) {
        List<InboundOrderItem> items = cmd.items().stream()
            .map(line -> InboundOrderItem.create(
                line.skuId(), line.expectedQty(),
                line.batchNo(), line.productionDate(), line.expiryDate()))
            .toList();

        InboundOrder order = InboundOrder.create(
            cmd.bizType(), cmd.warehouseId(), cmd.ownerId(),
            cmd.supplierId(), cmd.expectedArrivalDate(), cmd.remark(), items);

        orderRepository.save(order);
    }

    public void receive(Long orderId, ReceiveCommand cmd) {
        InboundOrder order = getOrderOrThrow(orderId);

        ReceiveRecord record = order.receive(
            cmd.itemId(), cmd.qty(), cmd.batchNo(),
            cmd.productionDate(), cmd.expiryDate(), cmd.operatorId());

        orderRepository.save(order);
        orderRepository.saveReceiveRecord(record);

        // Add stock to inventory at default staging location
        Long defaultLocationId = 1L;
        inventoryAppService.addStock(new AddStockCommand(
            order.getWarehouseId(),
            order.getOwnerId(),
            record.getSkuId(),
            defaultLocationId,
            cmd.batchNo(),
            cmd.qty(),
            "INBOUND",
            order.getOrderNo(),
            cmd.operatorId()
        ));

        // Create putaway task
        PutawayTask putawayTask = PutawayTask.create(
            orderId, cmd.itemId(), record.getSkuId(),
            cmd.qty(), cmd.batchNo(), cmd.operatorId());
        putawayTaskRepository.save(putawayTask);
    }

    public void cancelOrder(Long orderId) {
        InboundOrder order = getOrderOrThrow(orderId);
        order.cancel();
        orderRepository.save(order);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getOrderDetail(Long orderId) {
        InboundOrder order = getOrderOrThrow(orderId);
        return Map.of("order", toOrderMap(order), "items", toItemsList(order.getItems()));
    }

    @Transactional(readOnly = true)
    public Map<String, Object> listOrders(String orderNo, String status, Long warehouseId, int page, int size) {
        InboundOrderPage result = orderRepository.findByCondition(orderNo, status, warehouseId, page, size);
        List<Map<String, Object>> records = result.records().stream().map(this::toOrderMap).toList();
        return Map.of("records", records, "total", result.total());
    }

    public void confirmPutaway(Long taskId, Long toLocationId, Long operatorId) {
        PutawayTask task = putawayTaskRepository.findById(taskId)
            .orElseThrow(() -> new BusinessException(404, "Putaway task not found"));

        task.confirm(toLocationId, operatorId);
        putawayTaskRepository.save(task);

        // Update item putaway qty and check order completion
        if (task.getOrderId() != null && task.getOrderItemId() != null) {
            InboundOrder order = getOrderOrThrow(task.getOrderId());
            InboundOrderItem item = order.getItems().stream()
                .filter(i -> i.getId().equals(task.getOrderItemId()))
                .findFirst().orElse(null);
            if (item != null) {
                item.addPutawayQty(task.getQty());
                if (order.areAllItemsFullyPutaway()) {
                    order.complete();
                }
                orderRepository.save(order);
            }
        }
    }

    public void createPutawayTask(CreatePutawayTaskCommand cmd) {
        PutawayTask task = PutawayTask.create(
            cmd.orderId(), null, cmd.skuId(),
            cmd.qty(), cmd.batchNo(), null);
        putawayTaskRepository.save(task);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> listPutawayTasks(String status, int page, int size) {
        PutawayTaskPage result = putawayTaskRepository.findByCondition(status, page, size);
        List<Map<String, Object>> records = result.records().stream().map(this::toTaskMap).toList();
        return Map.of("records", records, "total", result.total());
    }

    // ======== Private helpers ========

    private InboundOrder getOrderOrThrow(Long orderId) {
        return orderRepository.findById(orderId)
            .orElseThrow(() -> new BusinessException(404, "Inbound order not found"));
    }

    private Map<String, Object> toOrderMap(InboundOrder order) {
        java.util.LinkedHashMap<String, Object> map = new java.util.LinkedHashMap<>();
        map.put("id", order.getId());
        map.put("orderNo", order.getOrderNo());
        map.put("bizType", order.getBizType());
        map.put("warehouseId", order.getWarehouseId());
        map.put("ownerId", order.getOwnerId());
        map.put("supplierId", order.getSupplierId());
        map.put("expectedArrivalDate", order.getExpectedArrivalDate());
        map.put("status", order.getStatus().name());
        map.put("remark", order.getRemark());
        map.put("createdAt", order.getCreatedAt());
        map.put("updatedAt", order.getUpdatedAt());
        return map;
    }

    private List<Map<String, Object>> toItemsList(List<InboundOrderItem> items) {
        return items.stream().map(item -> {
            java.util.LinkedHashMap<String, Object> map = new java.util.LinkedHashMap<>();
            map.put("id", item.getId());
            map.put("orderId", item.getOrderId());
            map.put("skuId", item.getSkuId());
            map.put("expectedQty", item.getExpectedQty());
            map.put("receivedQty", item.getReceivedQty());
            map.put("putawayQty", item.getPutawayQty());
            map.put("batchNo", item.getBatchNo());
            map.put("productionDate", item.getProductionDate());
            map.put("expiryDate", item.getExpiryDate());
            map.put("status", item.getStatus());
            return (Map<String, Object>) map;
        }).toList();
    }

    private Map<String, Object> toTaskMap(PutawayTask task) {
        java.util.LinkedHashMap<String, Object> map = new java.util.LinkedHashMap<>();
        map.put("id", task.getId());
        map.put("orderId", task.getOrderId());
        map.put("orderItemId", task.getOrderItemId());
        map.put("skuId", task.getSkuId());
        map.put("qty", task.getQty());
        map.put("fromLocationId", task.getFromLocationId());
        map.put("toLocationId", task.getToLocationId());
        map.put("batchNo", task.getBatchNo());
        map.put("status", task.getStatus().name());
        map.put("operatorId", task.getOperatorId());
        map.put("completedAt", task.getCompletedAt());
        map.put("createdAt", task.getCreatedAt());
        map.put("updatedAt", task.getUpdatedAt());
        return map;
    }
}
