package com.wms.inventory.application.dto;

import java.math.BigDecimal;

public record FreezeStockCommand(Long inventoryId, BigDecimal quantity, String bizType, String remark) {}
