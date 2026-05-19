package com.wms.outbound.domain.model;

import java.math.BigDecimal;

public class OutboundOrderItem {
    private Long id;
    private Long orderId;
    private Long skuId;
    private BigDecimal requiredQty;
    private BigDecimal allocatedQty;
    private BigDecimal pickedQty;
    private String batchNo;
    private String status;

    private OutboundOrderItem() {}

    public static OutboundOrderItem create(Long skuId, BigDecimal requiredQty, String batchNo) {
        OutboundOrderItem item = new OutboundOrderItem();
        item.skuId = skuId;
        item.requiredQty = requiredQty;
        item.allocatedQty = BigDecimal.ZERO;
        item.pickedQty = BigDecimal.ZERO;
        item.batchNo = batchNo;
        item.status = "NEW";
        return item;
    }

    public BigDecimal getRemainingToAllocate() {
        return requiredQty.subtract(allocatedQty);
    }

    public void addAllocated(BigDecimal qty) {
        this.allocatedQty = this.allocatedQty.add(qty);
        this.status = "ALLOCATED";
    }

    public void addPicked(BigDecimal qty) {
        this.pickedQty = this.pickedQty.add(qty);
    }

    public Long getId() { return id; }
    public Long getOrderId() { return orderId; }
    public Long getSkuId() { return skuId; }
    public BigDecimal getRequiredQty() { return requiredQty; }
    public BigDecimal getAllocatedQty() { return allocatedQty; }
    public BigDecimal getPickedQty() { return pickedQty; }
    public String getBatchNo() { return batchNo; }
    public String getStatus() { return status; }

    public void setId(Long id) { this.id = id; }
    public void setOrderId(Long orderId) { this.orderId = orderId; }

    public static OutboundOrderItem reconstitute(Long id, Long orderId, Long skuId,
                                                  BigDecimal requiredQty, BigDecimal allocatedQty,
                                                  BigDecimal pickedQty, String batchNo, String status) {
        OutboundOrderItem item = new OutboundOrderItem();
        item.id = id;
        item.orderId = orderId;
        item.skuId = skuId;
        item.requiredQty = requiredQty;
        item.allocatedQty = allocatedQty;
        item.pickedQty = pickedQty;
        item.batchNo = batchNo;
        item.status = status;
        return item;
    }
}
