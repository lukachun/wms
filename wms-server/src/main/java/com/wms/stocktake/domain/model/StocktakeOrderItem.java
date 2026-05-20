package com.wms.stocktake.domain.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class StocktakeOrderItem {

    private Long id;
    private Long orderId;
    private Long locationId;
    private Long skuId;
    private String batchNo;
    private BigDecimal systemQty;
    private BigDecimal actualQty;
    private BigDecimal diffQty;
    private String diffReason;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    private StocktakeOrderItem() {}

    public static StocktakeOrderItem create(Long locationId, Long skuId, String batchNo, BigDecimal systemQty) {
        StocktakeOrderItem item = new StocktakeOrderItem();
        item.locationId = locationId;
        item.skuId = skuId;
        item.batchNo = batchNo;
        item.systemQty = systemQty;
        item.status = "CREATED";
        item.createdAt = LocalDateTime.now();
        item.updatedAt = LocalDateTime.now();
        return item;
    }

    public void count(BigDecimal actualQty) {
        this.actualQty = actualQty;
        this.diffQty = actualQty.subtract(this.systemQty);
        this.status = "COUNTED";
        this.updatedAt = LocalDateTime.now();
    }

    public boolean isCounted() {
        return "COUNTED".equals(this.status);
    }

    public boolean hasDiff() {
        return this.diffQty != null && this.diffQty.compareTo(BigDecimal.ZERO) != 0;
    }

    // Getters
    public Long getId() { return id; }
    public Long getOrderId() { return orderId; }
    public Long getLocationId() { return locationId; }
    public Long getSkuId() { return skuId; }
    public String getBatchNo() { return batchNo; }
    public BigDecimal getSystemQty() { return systemQty; }
    public BigDecimal getActualQty() { return actualQty; }
    public BigDecimal getDiffQty() { return diffQty; }
    public String getDiffReason() { return diffReason; }
    public String getStatus() { return status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }

    // Setters for persistence
    public void setId(Long id) { this.id = id; }
    public void setOrderId(Long orderId) { this.orderId = orderId; }

    public static StocktakeOrderItem reconstitute(Long id, Long orderId, Long locationId, Long skuId,
                                                   String batchNo, BigDecimal systemQty, BigDecimal actualQty,
                                                   BigDecimal diffQty, String diffReason, String status,
                                                   LocalDateTime createdAt, LocalDateTime updatedAt) {
        StocktakeOrderItem item = new StocktakeOrderItem();
        item.id = id;
        item.orderId = orderId;
        item.locationId = locationId;
        item.skuId = skuId;
        item.batchNo = batchNo;
        item.systemQty = systemQty;
        item.actualQty = actualQty;
        item.diffQty = diffQty;
        item.diffReason = diffReason;
        item.status = status;
        item.createdAt = createdAt;
        item.updatedAt = updatedAt;
        return item;
    }
}
