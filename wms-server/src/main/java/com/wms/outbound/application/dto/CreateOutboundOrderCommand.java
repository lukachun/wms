package com.wms.outbound.application.dto;

import java.util.List;

public record CreateOutboundOrderCommand(
    String bizType,
    Long warehouseId,
    Long ownerId,
    Long customerId,
    String remark,
    List<OutboundItemLine> items
) {}
