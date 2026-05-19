package com.wms.inbound.domain.model;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.math.BigDecimal;

public class InboundOrder {

    private Long id;
    private String orderNo;
    private String bizType;
    private Long warehouseId;
    private Long ownerId;
    private Long supplierId;
    private LocalDate expectedArrivalDate;
    private InboundOrderStatus status;
    private String remark;
    private List<InboundOrderItem> items = new ArrayList<>();
    private Integer deleted;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    private InboundOrder() {}

    public static InboundOrder create(String bizType, Long warehouseId, Long ownerId,
                                       Long supplierId, LocalDate expectedArrivalDate,
                                       String remark, List<InboundOrderItem> items) {
        InboundOrder order = new InboundOrder();
        order.orderNo = generateOrderNo();
        order.bizType = bizType;
        order.warehouseId = warehouseId;
        order.ownerId = ownerId;
        order.supplierId = supplierId;
        order.expectedArrivalDate = expectedArrivalDate;
        order.remark = remark;
        order.status = InboundOrderStatus.NEW;
        order.deleted = 0;
        order.createdAt = LocalDateTime.now();
        order.updatedAt = LocalDateTime.now();
        order.items = new ArrayList<>(items);
        return order;
    }

    public ReceiveRecord receive(Long itemId, BigDecimal qty, String batchNo,
                                  LocalDate productionDate, LocalDate expiryDate, Long operatorId) {
        assertCanReceive();
        InboundOrderItem item = findItemById(itemId);
        item.receive(qty);
        updateStatusAfterReceive();

        return ReceiveRecord.create(this.id, itemId, item.getSkuId(),
            qty, batchNo, productionDate, expiryDate, operatorId);
    }

    public void cancel() {
        if (this.status != InboundOrderStatus.NEW) {
            throw new IllegalStateException("Only orders with status NEW can be cancelled");
        }
        this.status = InboundOrderStatus.CANCELLED;
        this.updatedAt = LocalDateTime.now();
    }

    public void complete() {
        this.status.assertCanTransitionTo(InboundOrderStatus.COMPLETED);
        this.status = InboundOrderStatus.COMPLETED;
        this.updatedAt = LocalDateTime.now();
    }

    public boolean areAllItemsFullyPutaway() {
        return items.stream().allMatch(InboundOrderItem::isFullyPutaway);
    }

    private void assertCanReceive() {
        if (this.status == InboundOrderStatus.CANCELLED || this.status == InboundOrderStatus.COMPLETED) {
            throw new IllegalStateException("Order cannot be received in current status: " + this.status);
        }
    }

    private InboundOrderItem findItemById(Long itemId) {
        return items.stream()
            .filter(i -> i.getId().equals(itemId))
            .findFirst()
            .orElseThrow(() -> new IllegalArgumentException("Order item not found: " + itemId));
    }

    private void updateStatusAfterReceive() {
        boolean allReceived = items.stream().allMatch(InboundOrderItem::isFullyReceived);
        if (allReceived) {
            this.status = InboundOrderStatus.RECEIVED;
        } else {
            this.status = InboundOrderStatus.PARTIAL_RECEIVED;
        }
        this.updatedAt = LocalDateTime.now();
    }

    private static String generateOrderNo() {
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        String random = String.format("%04d", new Random().nextInt(10000));
        return "IN" + timestamp + random;
    }

    // Getters
    public Long getId() { return id; }
    public String getOrderNo() { return orderNo; }
    public String getBizType() { return bizType; }
    public Long getWarehouseId() { return warehouseId; }
    public Long getOwnerId() { return ownerId; }
    public Long getSupplierId() { return supplierId; }
    public LocalDate getExpectedArrivalDate() { return expectedArrivalDate; }
    public InboundOrderStatus getStatus() { return status; }
    public String getRemark() { return remark; }
    public List<InboundOrderItem> getItems() { return items; }
    public Integer getDeleted() { return deleted; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }

    public void setId(Long id) { this.id = id; }

    public static InboundOrder reconstitute(Long id, String orderNo, String bizType,
                                             Long warehouseId, Long ownerId, Long supplierId,
                                             LocalDate expectedArrivalDate, InboundOrderStatus status,
                                             String remark, Integer deleted,
                                             LocalDateTime createdAt, LocalDateTime updatedAt,
                                             List<InboundOrderItem> items) {
        InboundOrder order = new InboundOrder();
        order.id = id;
        order.orderNo = orderNo;
        order.bizType = bizType;
        order.warehouseId = warehouseId;
        order.ownerId = ownerId;
        order.supplierId = supplierId;
        order.expectedArrivalDate = expectedArrivalDate;
        order.status = status;
        order.remark = remark;
        order.deleted = deleted;
        order.createdAt = createdAt;
        order.updatedAt = updatedAt;
        order.items = items != null ? items : new ArrayList<>();
        return order;
    }
}
