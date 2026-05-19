package com.wms.inbound.application.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ReceiveCommand(
    Long itemId,
    BigDecimal qty,
    String batchNo,
    LocalDate productionDate,
    LocalDate expiryDate,
    Long operatorId
) {}
