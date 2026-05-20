package com.wms.stocktake.domain.model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class StocktakeOrder {

    private Long id;
    private String orderNo;
    private Long warehouseId;
    private String stocktakeType;
    private String stocktakeMethod;
    private StocktakeStatus status;
    private String remark;
    private Long createdBy;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Integer deleted;
    private List<StocktakeOrderItem> items = new ArrayList<>();

    private StocktakeOrder() {}

    public static StocktakeOrder create(Long warehouseId, String stocktakeType,
                                         String stocktakeMethod, String remark) {
        StocktakeOrder order = new StocktakeOrder();
        order.orderNo = generateOrderNo();
        order.warehouseId = warehouseId;
        order.stocktakeType = stocktakeType;
        order.stocktakeMethod = stocktakeMethod;
        order.remark = remark;
        order.status = StocktakeStatus.CREATED;
        order.deleted = 0;
        order.createdAt = LocalDateTime.now();
        order.updatedAt = LocalDateTime.now();
        return order;
    }

    public void addItem(StocktakeOrderItem item) {
        item.setOrderId(this.id);
        this.items.add(item);
    }

    public void countItems(List<CountEntry> counts) {
        if (!status.canCount()) {
            throw new IllegalStateException("Cannot count items in status: " + status);
        }

        for (CountEntry entry : counts) {
            StocktakeOrderItem item = findItemById(entry.itemId());
            item.count(entry.actualQty());
        }

        // Check if all items are counted
        boolean allCounted = items.stream().allMatch(StocktakeOrderItem::isCounted);
        if (allCounted) {
            this.status = StocktakeStatus.PENDING_REVIEW;
            this.updatedAt = LocalDateTime.now();
        }
    }

    public void review() {
        if (!status.canReview()) {
            throw new IllegalStateException("Order status must be PENDING_REVIEW to review");
        }
        this.status = StocktakeStatus.REVIEWED;
        this.updatedAt = LocalDateTime.now();
    }

    public void markCompleted() {
        if (!status.canAdjust()) {
            throw new IllegalStateException("Order status must be REVIEWED to adjust inventory");
        }
        this.status = StocktakeStatus.COMPLETED;
        this.updatedAt = LocalDateTime.now();
    }

    public List<StocktakeOrderItem> getItemsWithDiff() {
        return items.stream().filter(StocktakeOrderItem::hasDiff).toList();
    }

    private StocktakeOrderItem findItemById(Long itemId) {
        return items.stream()
            .filter(i -> i.getId().equals(itemId))
            .findFirst()
            .orElseThrow(() -> new IllegalArgumentException("Invalid stocktake item: " + itemId));
    }

    private static String generateOrderNo() {
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        String random = String.format("%04d", new Random().nextInt(10000));
        return "ST" + timestamp + random;
    }

    // Getters
    public Long getId() { return id; }
    public String getOrderNo() { return orderNo; }
    public Long getWarehouseId() { return warehouseId; }
    public String getStocktakeType() { return stocktakeType; }
    public String getStocktakeMethod() { return stocktakeMethod; }
    public StocktakeStatus getStatus() { return status; }
    public String getRemark() { return remark; }
    public Long getCreatedBy() { return createdBy; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public Integer getDeleted() { return deleted; }
    public List<StocktakeOrderItem> getItems() { return items; }

    public void setId(Long id) { this.id = id; }

    public static StocktakeOrder reconstitute(Long id, String orderNo, Long warehouseId,
                                               String stocktakeType, String stocktakeMethod,
                                               StocktakeStatus status, String remark, Long createdBy,
                                               LocalDateTime createdAt, LocalDateTime updatedAt,
                                               Integer deleted, List<StocktakeOrderItem> items) {
        StocktakeOrder order = new StocktakeOrder();
        order.id = id;
        order.orderNo = orderNo;
        order.warehouseId = warehouseId;
        order.stocktakeType = stocktakeType;
        order.stocktakeMethod = stocktakeMethod;
        order.status = status;
        order.remark = remark;
        order.createdBy = createdBy;
        order.createdAt = createdAt;
        order.updatedAt = updatedAt;
        order.deleted = deleted;
        order.items = items != null ? items : new ArrayList<>();
        return order;
    }
}
