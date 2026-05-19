package com.wms.inbound.application.dto;

import java.time.LocalDate;
import java.util.List;

public record CreateOrderCommand(
    String bizType,
    Long warehouseId,
    Long ownerId,
    Long supplierId,
    LocalDate expectedArrivalDate,
    String remark,
    List<ItemLine> items
) {}
