package com.wms.inventory.application.dto;

import java.math.BigDecimal;

public record DeductStockCommand(Long inventoryId, BigDecimal quantity, String bizType, String bizNo) {}
