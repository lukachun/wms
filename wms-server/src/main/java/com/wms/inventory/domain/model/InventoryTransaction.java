package com.wms.inventory.domain.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class InventoryTransaction {

    private Long id;
    private String bizType;
    private String bizNo;
    private Long warehouseId;
    private Long ownerId;
    private Long skuId;
    private Long locationId;
    private String batchNo;
    private BigDecimal changeQty;
    private BigDecimal beforeQty;
    private BigDecimal afterQty;
    private Long operatorId;
    private LocalDateTime operateTime;
    private String remark;

    private InventoryTransaction() {}

    public static InventoryTransaction record(Inventory inventory, String bizType, String bizNo,
                                              BigDecimal changeQty, BigDecimal beforeQty,
                                              BigDecimal afterQty, Long operatorId, String remark) {
        InventoryTransaction tx = new InventoryTransaction();
        tx.bizType = bizType;
        tx.bizNo = bizNo;
        tx.warehouseId = inventory.getWarehouseId();
        tx.ownerId = inventory.getOwnerId();
        tx.skuId = inventory.getSkuId();
        tx.locationId = inventory.getLocationId();
        tx.batchNo = inventory.getBatchNo();
        tx.changeQty = changeQty;
        tx.beforeQty = beforeQty;
        tx.afterQty = afterQty;
        tx.operatorId = operatorId;
        tx.operateTime = LocalDateTime.now();
        tx.remark = remark;
        return tx;
    }

    public Long getId() { return id; }
    public String getBizType() { return bizType; }
    public String getBizNo() { return bizNo; }
    public Long getWarehouseId() { return warehouseId; }
    public Long getOwnerId() { return ownerId; }
    public Long getSkuId() { return skuId; }
    public Long getLocationId() { return locationId; }
    public String getBatchNo() { return batchNo; }
    public BigDecimal getChangeQty() { return changeQty; }
    public BigDecimal getBeforeQty() { return beforeQty; }
    public BigDecimal getAfterQty() { return afterQty; }
    public Long getOperatorId() { return operatorId; }
    public LocalDateTime getOperateTime() { return operateTime; }
    public String getRemark() { return remark; }

    public void setId(Long id) { this.id = id; }
}
