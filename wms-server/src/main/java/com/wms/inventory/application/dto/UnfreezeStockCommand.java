package com.wms.inventory.application.dto;

import java.math.BigDecimal;

public record UnfreezeStockCommand(Long inventoryId, BigDecimal quantity, String bizType, String remark) {}
