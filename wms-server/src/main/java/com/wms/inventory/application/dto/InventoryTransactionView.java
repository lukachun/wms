package com.wms.inventory.application.dto;

import com.wms.inventory.domain.model.InventoryTransaction;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record InventoryTransactionView(
    Long id, String bizType, String bizNo, Long warehouseId, Long skuId,
    Long locationId, String batchNo, BigDecimal changeQty, BigDecimal beforeQty,
    BigDecimal afterQty, Long operatorId, LocalDateTime operateTime, String remark
) {
    public static InventoryTransactionView from(InventoryTransaction tx) {
        return new InventoryTransactionView(
            tx.getId(), tx.getBizType(), tx.getBizNo(),
            tx.getWarehouseId(), tx.getSkuId(), tx.getLocationId(),
            tx.getBatchNo(), tx.getChangeQty(), tx.getBeforeQty(),
            tx.getAfterQty(), tx.getOperatorId(), tx.getOperateTime(), tx.getRemark()
        );
    }
}
