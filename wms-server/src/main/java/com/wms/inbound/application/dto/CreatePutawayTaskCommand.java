package com.wms.inbound.application.dto;

import java.math.BigDecimal;

public record CreatePutawayTaskCommand(
    Long orderId,
    Long skuId,
    BigDecimal qty,
    Long fromLocationId,
    Long toLocationId,
    String batchNo
) {}
