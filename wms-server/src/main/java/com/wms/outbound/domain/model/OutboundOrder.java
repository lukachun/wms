package com.wms.outbound.domain.model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public class OutboundOrder {
    private Long id;
    private String orderNo;
    private String bizType;
    private Long warehouseId;
    private Long ownerId;
    private Long customerId;
    private OutboundOrderStatus status;
    private String remark;
    private Integer deleted;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private List<OutboundOrderItem> items = new ArrayList<>();

    private OutboundOrder() {}

    public static OutboundOrder create(String bizType, Long warehouseId, Long ownerId,
                                        Long customerId, String remark, List<OutboundOrderItem> items) {
        OutboundOrder order = new OutboundOrder();
        order.orderNo = generateOrderNo();
        order.bizType = bizType;
        order.warehouseId = warehouseId;
        order.ownerId = ownerId;
        order.customerId = customerId;
        order.remark = remark;
        order.status = OutboundOrderStatus.NEW;
        order.deleted = 0;
        order.createdAt = LocalDateTime.now();
        order.updatedAt = LocalDateTime.now();
        order.items = new ArrayList<>(items);
        return order;
    }

    public void assertCanAllocate() {
        if (!status.canAllocate()) {
            throw new IllegalStateException("Order can only be allocated when status is NEW, current: " + status);
        }
    }

    public void markAllocated() {
        this.status = OutboundOrderStatus.ALLOCATED;
        this.updatedAt = LocalDateTime.now();
    }

    public void markPicked() {
        this.status = OutboundOrderStatus.PICKED;
        this.updatedAt = LocalDateTime.now();
    }

    public void ship() {
        if (!status.canShip()) {
            throw new IllegalStateException("Order can only be shipped when status is PICKED, current: " + status);
        }
        this.status = OutboundOrderStatus.SHIPPED;
        this.updatedAt = LocalDateTime.now();
    }

    public void cancel() {
        if (!status.canCancel()) {
            throw new IllegalStateException("Order can only be cancelled when status is NEW or ALLOCATED, current: " + status);
        }
        this.status = OutboundOrderStatus.CANCELLED;
        this.updatedAt = LocalDateTime.now();
    }

    public boolean isAllocated() { return this.status == OutboundOrderStatus.ALLOCATED; }

    private static String generateOrderNo() {
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        String random = String.format("%04d", ThreadLocalRandom.current().nextInt(10000));
        return "OUT" + timestamp + random;
    }

    public Long getId() { return id; }
    public String getOrderNo() { return orderNo; }
    public String getBizType() { return bizType; }
    public Long getWarehouseId() { return warehouseId; }
    public Long getOwnerId() { return ownerId; }
    public Long getCustomerId() { return customerId; }
    public OutboundOrderStatus getStatus() { return status; }
    public String getRemark() { return remark; }
    public Integer getDeleted() { return deleted; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public List<OutboundOrderItem> getItems() { return items; }

    public void setId(Long id) { this.id = id; }

    public static OutboundOrder reconstitute(Long id, String orderNo, String bizType,
                                              Long warehouseId, Long ownerId, Long customerId,
                                              OutboundOrderStatus status, String remark,
                                              Integer deleted, LocalDateTime createdAt,
                                              LocalDateTime updatedAt, List<OutboundOrderItem> items) {
        OutboundOrder order = new OutboundOrder();
        order.id = id;
        order.orderNo = orderNo;
        order.bizType = bizType;
        order.warehouseId = warehouseId;
        order.ownerId = ownerId;
        order.customerId = customerId;
        order.status = status;
        order.remark = remark;
        order.deleted = deleted;
        order.createdAt = createdAt;
        order.updatedAt = updatedAt;
        order.items = items != null ? items : new ArrayList<>();
        return order;
    }
}
