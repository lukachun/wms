package com.wms.inventory.application.dto;

import java.math.BigDecimal;

public record AdjustStockCommand(Long inventoryId, BigDecimal adjustQty, String bizNo, Long operatorId) {}
