package com.wms.stocktake.application.dto;

import java.util.List;

public record CreateStocktakeCommand(
    Long warehouseId,
    String stocktakeType,
    String stocktakeMethod,
    String remark,
    List<Long> locationIds
) {}
