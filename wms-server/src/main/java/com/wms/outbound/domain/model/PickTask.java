package com.wms.outbound.domain.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class PickTask {
    private Long id;
    private Long orderId;
    private Long orderItemId;
    private Long skuId;
    private Long locationId;
    private String batchNo;
    private BigDecimal requiredQty;
    private BigDecimal pickedQty;
    private PickTaskStatus status;
    private Long operatorId;
    private LocalDateTime completedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    private PickTask() {}

    public static PickTask create(Long orderId, Long orderItemId, Long skuId,
                                   Long locationId, String batchNo, BigDecimal requiredQty) {
        PickTask task = new PickTask();
        task.orderId = orderId;
        task.orderItemId = orderItemId;
        task.skuId = skuId;
        task.locationId = locationId;
        task.batchNo = batchNo;
        task.requiredQty = requiredQty;
        task.pickedQty = BigDecimal.ZERO;
        task.status = PickTaskStatus.PENDING;
        task.createdAt = LocalDateTime.now();
        task.updatedAt = LocalDateTime.now();
        return task;
    }

    public void confirm(BigDecimal pickedQty, Long operatorId) {
        if (this.status == PickTaskStatus.COMPLETED) {
            throw new IllegalStateException("Pick task already completed");
        }
        this.pickedQty = pickedQty;
        this.status = PickTaskStatus.COMPLETED;
        this.operatorId = operatorId;
        this.completedAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    public void cancel() {
        this.status = PickTaskStatus.CANCELLED;
        this.updatedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public Long getOrderId() { return orderId; }
    public Long getOrderItemId() { return orderItemId; }
    public Long getSkuId() { return skuId; }
    public Long getLocationId() { return locationId; }
    public String getBatchNo() { return batchNo; }
    public BigDecimal getRequiredQty() { return requiredQty; }
    public BigDecimal getPickedQty() { return pickedQty; }
    public PickTaskStatus getStatus() { return status; }
    public Long getOperatorId() { return operatorId; }
    public LocalDateTime getCompletedAt() { return completedAt; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }

    public void setId(Long id) { this.id = id; }

    public static PickTask reconstitute(Long id, Long orderId, Long orderItemId, Long skuId,
                                         Long locationId, String batchNo, BigDecimal requiredQty,
                                         BigDecimal pickedQty, PickTaskStatus status, Long operatorId,
                                         LocalDateTime completedAt, LocalDateTime createdAt,
                                         LocalDateTime updatedAt) {
        PickTask task = new PickTask();
        task.id = id;
        task.orderId = orderId;
        task.orderItemId = orderItemId;
        task.skuId = skuId;
        task.locationId = locationId;
        task.batchNo = batchNo;
        task.requiredQty = requiredQty;
        task.pickedQty = pickedQty;
        task.status = status;
        task.operatorId = operatorId;
        task.completedAt = completedAt;
        task.createdAt = createdAt;
        task.updatedAt = updatedAt;
        return task;
    }
}
