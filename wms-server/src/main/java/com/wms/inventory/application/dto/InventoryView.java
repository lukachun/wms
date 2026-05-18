package com.wms.inventory.application.dto;

import com.wms.inventory.domain.model.Inventory;
import java.math.BigDecimal;

public record InventoryView(
    Long id, Long warehouseId, Long ownerId, Long skuId, Long locationId,
    String batchNo, String stockStatus,
    BigDecimal qtyOnHand, BigDecimal qtyAvailable, BigDecimal qtyLocked, BigDecimal qtyFrozen
) {
    public static InventoryView from(Inventory inv) {
        return new InventoryView(
            inv.getId(), inv.getWarehouseId(), inv.getOwnerId(),
            inv.getSkuId(), inv.getLocationId(), inv.getBatchNo(),
            inv.getStockStatus().name(),
            inv.getQtyOnHand().value(), inv.getQtyAvailable().value(),
            inv.getQtyLocked().value(), inv.getQtyFrozen().value()
        );
    }
}
