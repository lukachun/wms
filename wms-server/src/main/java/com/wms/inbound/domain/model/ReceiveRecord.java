package com.wms.inbound.domain.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public class ReceiveRecord {

    private Long id;
    private Long orderId;
    private Long orderItemId;
    private Long skuId;
    private BigDecimal qty;
    private String batchNo;
    private LocalDate productionDate;
    private LocalDate expiryDate;
    private Long operatorId;
    private LocalDateTime receiveTime;

    private ReceiveRecord() {}

    public static ReceiveRecord create(Long orderId, Long orderItemId, Long skuId,
                                        BigDecimal qty, String batchNo,
                                        LocalDate productionDate, LocalDate expiryDate,
                                        Long operatorId) {
        ReceiveRecord r = new ReceiveRecord();
        r.orderId = orderId;
        r.orderItemId = orderItemId;
        r.skuId = skuId;
        r.qty = qty;
        r.batchNo = batchNo;
        r.productionDate = productionDate;
        r.expiryDate = expiryDate;
        r.operatorId = operatorId;
        r.receiveTime = LocalDateTime.now();
        return r;
    }

    public Long getId() { return id; }
    public Long getOrderId() { return orderId; }
    public Long getOrderItemId() { return orderItemId; }
    public Long getSkuId() { return skuId; }
    public BigDecimal getQty() { return qty; }
    public String getBatchNo() { return batchNo; }
    public LocalDate getProductionDate() { return productionDate; }
    public LocalDate getExpiryDate() { return expiryDate; }
    public Long getOperatorId() { return operatorId; }
    public LocalDateTime getReceiveTime() { return receiveTime; }

    public void setId(Long id) { this.id = id; }
}
