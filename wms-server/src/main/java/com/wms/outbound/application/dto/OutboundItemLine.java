package com.wms.outbound.application.dto;

import java.math.BigDecimal;

public record OutboundItemLine(Long skuId, BigDecimal requiredQty, String batchNo) {}
