package com.wms.inbound.application.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ItemLine(
    Long skuId,
    BigDecimal expectedQty,
    String batchNo,
    LocalDate productionDate,
    LocalDate expiryDate
) {}
