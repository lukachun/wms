package com.wms.stocktake.application;

import com.wms.inventory.application.InventoryApplicationService;
import com.wms.inventory.application.dto.AdjustStockCommand;
import com.wms.inventory.application.dto.InventoryView;
import com.wms.shared.exception.BusinessException;
import com.wms.stocktake.application.dto.CreateStocktakeCommand;
import com.wms.stocktake.domain.model.CountEntry;
import com.wms.stocktake.domain.model.StocktakeOrder;
import com.wms.stocktake.domain.model.StocktakeOrderItem;
import com.wms.stocktake.domain.repository.StocktakeOrderPage;
import com.wms.stocktake.domain.repository.StocktakeOrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional
public class StocktakeApplicationService {

    private final StocktakeOrderRepository orderRepository;
    private final InventoryApplicationService inventoryAppService;

    public StocktakeApplicationService(StocktakeOrderRepository orderRepository,
                                        InventoryApplicationService inventoryAppService) {
        this.orderRepository = orderRepository;
        this.inventoryAppService = inventoryAppService;
    }

    public Map<String, Object> createOrder(CreateStocktakeCommand cmd) {
        StocktakeOrder order = StocktakeOrder.create(
            cmd.warehouseId(), cmd.stocktakeType(), cmd.stocktakeMethod(), cmd.remark());

        // Save first to get id
        order = orderRepository.save(order);

        // Snapshot inventory for each location
        for (Long locationId : cmd.locationIds()) {
            List<InventoryView> inventories = inventoryAppService.findByWarehouseAndLocation(
                cmd.warehouseId(), locationId);

            for (InventoryView inv : inventories) {
                StocktakeOrderItem item = StocktakeOrderItem.create(
                    locationId, inv.skuId(), inv.batchNo(), inv.qtyOnHand());
                order.addItem(item);
            }
        }

        // Save again with items
        order = orderRepository.save(order);

        return toOrderMap(order);
    }

    public void countItems(Long orderId, List<CountEntry> counts) {
        StocktakeOrder order = getOrderOrThrow(orderId);

        try {
            order.countItems(counts);
        } catch (IllegalStateException | IllegalArgumentException e) {
            throw new BusinessException(400, e.getMessage());
        }

        orderRepository.save(order);
    }

    public void reviewOrder(Long orderId) {
        StocktakeOrder order = getOrderOrThrow(orderId);

        try {
            order.review();
        } catch (IllegalStateException e) {
            throw new BusinessException(400, e.getMessage());
        }

        orderRepository.save(order);
    }

    public void adjustInventory(Long orderId, Long operatorId) {
        StocktakeOrder order = getOrderOrThrow(orderId);

        if (!order.getStatus().canAdjust()) {
            throw new BusinessException(400, "Order status must be REVIEWED to adjust inventory");
        }

        List<StocktakeOrderItem> itemsWithDiff = order.getItemsWithDiff();
        for (StocktakeOrderItem item : itemsWithDiff) {
            InventoryView inventory = inventoryAppService.findByWarehouseSkuLocationBatch(
                order.getWarehouseId(), item.getSkuId(), item.getLocationId(), item.getBatchNo());

            if (inventory != null) {
                inventoryAppService.adjustStock(new AdjustStockCommand(
                    inventory.id(), item.getDiffQty(), order.getOrderNo(), operatorId));
            }
        }

        order.markCompleted();
        orderRepository.save(order);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getOrderDetail(Long orderId) {
        StocktakeOrder order = getOrderOrThrow(orderId);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("order", toOrderMap(order));
        result.put("items", toItemsList(order.getItems()));
        return result;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> listOrders(String orderNo, String status, Long warehouseId, int page, int size) {
        StocktakeOrderPage result = orderRepository.findByCondition(orderNo, status, warehouseId, page, size);
        List<Map<String, Object>> records = result.records().stream().map(this::toOrderMap).toList();
        return Map.of("records", records, "total", result.total());
    }

    // ======== Private helpers ========

    private StocktakeOrder getOrderOrThrow(Long orderId) {
        return orderRepository.findById(orderId)
            .orElseThrow(() -> new BusinessException(404, "Stocktake order not found"));
    }

    private Map<String, Object> toOrderMap(StocktakeOrder order) {
        LinkedHashMap<String, Object> map = new LinkedHashMap<>();
        map.put("id", order.getId());
        map.put("orderNo", order.getOrderNo());
        map.put("warehouseId", order.getWarehouseId());
        map.put("stocktakeType", order.getStocktakeType());
        map.put("stocktakeMethod", order.getStocktakeMethod());
        map.put("status", order.getStatus().name());
        map.put("remark", order.getRemark());
        map.put("createdBy", order.getCreatedBy());
        map.put("createdAt", order.getCreatedAt());
        map.put("updatedAt", order.getUpdatedAt());
        return map;
    }

    private List<Map<String, Object>> toItemsList(List<StocktakeOrderItem> items) {
        return items.stream().map(item -> {
            LinkedHashMap<String, Object> map = new LinkedHashMap<>();
            map.put("id", item.getId());
            map.put("orderId", item.getOrderId());
            map.put("locationId", item.getLocationId());
            map.put("skuId", item.getSkuId());
            map.put("batchNo", item.getBatchNo());
            map.put("systemQty", item.getSystemQty());
            map.put("actualQty", item.getActualQty());
            map.put("diffQty", item.getDiffQty());
            map.put("diffReason", item.getDiffReason());
            map.put("status", item.getStatus());
            map.put("createdAt", item.getCreatedAt());
            map.put("updatedAt", item.getUpdatedAt());
            return (Map<String, Object>) map;
        }).toList();
    }
}
