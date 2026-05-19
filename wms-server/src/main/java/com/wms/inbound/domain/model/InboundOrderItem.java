package com.wms.inbound.domain.model;

import java.math.BigDecimal;
import java.time.LocalDate;

public class InboundOrderItem {

    private Long id;
    private Long orderId;
    private Long skuId;
    private BigDecimal expectedQty;
    private BigDecimal receivedQty;
    private BigDecimal putawayQty;
    private String batchNo;
    private LocalDate productionDate;
    private LocalDate expiryDate;
    private String status;

    private InboundOrderItem() {}

    public static InboundOrderItem create(Long skuId, BigDecimal expectedQty,
                                           String batchNo, LocalDate productionDate, LocalDate expiryDate) {
        InboundOrderItem item = new InboundOrderItem();
        item.skuId = skuId;
        item.expectedQty = expectedQty;
        item.receivedQty = BigDecimal.ZERO;
        item.putawayQty = BigDecimal.ZERO;
        item.batchNo = batchNo;
        item.productionDate = productionDate;
        item.expiryDate = expiryDate;
        item.status = "PENDING";
        return item;
    }

    public void receive(BigDecimal qty) {
        BigDecimal remaining = expectedQty.subtract(receivedQty);
        if (qty.compareTo(remaining) > 0) {
            throw new IllegalArgumentException(
                "Receive qty exceeds remaining expected qty. Remaining: " + remaining);
        }
        this.receivedQty = this.receivedQty.add(qty);
        this.status = isFullyReceived() ? "RECEIVED" : "PARTIAL_RECEIVED";
    }

    public void addPutawayQty(BigDecimal qty) {
        this.putawayQty = this.putawayQty.add(qty);
        if (this.putawayQty.compareTo(this.receivedQty) >= 0) {
            this.status = "PUTAWAY";
        }
    }

    public boolean isFullyReceived() {
        return receivedQty.compareTo(expectedQty) >= 0;
    }

    public boolean isFullyPutaway() {
        return putawayQty.compareTo(receivedQty) >= 0 && isFullyReceived();
    }

    // Getters
    public Long getId() { return id; }
    public Long getOrderId() { return orderId; }
    public Long getSkuId() { return skuId; }
    public BigDecimal getExpectedQty() { return expectedQty; }
    public BigDecimal getReceivedQty() { return receivedQty; }
    public BigDecimal getPutawayQty() { return putawayQty; }
    public String getBatchNo() { return batchNo; }
    public LocalDate getProductionDate() { return productionDate; }
    public LocalDate getExpiryDate() { return expiryDate; }
    public String getStatus() { return status; }

    // For repository
    public void setId(Long id) { this.id = id; }
    public void setOrderId(Long orderId) { this.orderId = orderId; }

    public static InboundOrderItem reconstitute(Long id, Long orderId, Long skuId,
                                                 BigDecimal expectedQty, BigDecimal receivedQty,
                                                 BigDecimal putawayQty, String batchNo,
                                                 LocalDate productionDate, LocalDate expiryDate, String status) {
        InboundOrderItem item = new InboundOrderItem();
        item.id = id;
        item.orderId = orderId;
        item.skuId = skuId;
        item.expectedQty = expectedQty;
        item.receivedQty = receivedQty;
        item.putawayQty = putawayQty;
        item.batchNo = batchNo;
        item.productionDate = productionDate;
        item.expiryDate = expiryDate;
        item.status = status;
        return item;
    }
}
