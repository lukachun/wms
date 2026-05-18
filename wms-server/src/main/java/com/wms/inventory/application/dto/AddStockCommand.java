package com.wms.inventory.application.dto;

import java.math.BigDecimal;

public record AddStockCommand(
    Long warehouseId, Long ownerId, Long skuId, Long locationId,
    String batchNo, BigDecimal quantity, String bizType, String bizNo, Long operatorId
) {}
