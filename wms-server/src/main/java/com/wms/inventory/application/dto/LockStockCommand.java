package com.wms.inventory.application.dto;

import java.math.BigDecimal;

public record LockStockCommand(Long inventoryId, BigDecimal quantity, String bizType, String bizNo) {}
