package com.wms.inbound.domain.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class PutawayTask {

    private Long id;
    private Long orderId;
    private Long orderItemId;
    private Long skuId;
    private BigDecimal qty;
    private Long fromLocationId;
    private Long toLocationId;
    private String batchNo;
    private PutawayTaskStatus status;
    private Long operatorId;
    private LocalDateTime completedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    private PutawayTask() {}

    public static PutawayTask create(Long orderId, Long orderItemId, Long skuId,
                                      BigDecimal qty, String batchNo, Long operatorId) {
        PutawayTask task = new PutawayTask();
        task.orderId = orderId;
        task.orderItemId = orderItemId;
        task.skuId = skuId;
        task.qty = qty;
        task.batchNo = batchNo;
        task.status = PutawayTaskStatus.PENDING;
        task.operatorId = operatorId;
        task.createdAt = LocalDateTime.now();
        task.updatedAt = LocalDateTime.now();
        return task;
    }

    public void confirm(Long toLocationId, Long operatorId) {
        if (this.status == PutawayTaskStatus.COMPLETED) {
            throw new IllegalStateException("Task is already completed");
        }
        this.status = PutawayTaskStatus.COMPLETED;
        this.toLocationId = toLocationId;
        this.operatorId = operatorId;
        this.completedAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public Long getOrderId() { return orderId; }
    public Long getOrderItemId() { return orderItemId; }
    public Long getSkuId() { return skuId; }
    public BigDecimal getQty() { return qty; }
    public Long getFromLocationId() { return fromLocationId; }
    public Long getToLocationId() { return toLocationId; }
    public String getBatchNo() { return batchNo; }
    public PutawayTaskStatus getStatus() { return status; }
    public Long getOperatorId() { return operatorId; }
    public LocalDateTime getCompletedAt() { return completedAt; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }

    public void setId(Long id) { this.id = id; }

    public static PutawayTask reconstitute(Long id, Long orderId, Long orderItemId, Long skuId,
                                            BigDecimal qty, Long fromLocationId, Long toLocationId,
                                            String batchNo, PutawayTaskStatus status, Long operatorId,
                                            LocalDateTime completedAt, LocalDateTime createdAt,
                                            LocalDateTime updatedAt) {
        PutawayTask task = new PutawayTask();
        task.id = id;
        task.orderId = orderId;
        task.orderItemId = orderItemId;
        task.skuId = skuId;
        task.qty = qty;
        task.fromLocationId = fromLocationId;
        task.toLocationId = toLocationId;
        task.batchNo = batchNo;
        task.status = status;
        task.operatorId = operatorId;
        task.completedAt = completedAt;
        task.createdAt = createdAt;
        task.updatedAt = updatedAt;
        return task;
    }
}
