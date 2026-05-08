package com.wms.modules.stocktake.model.dto;

import lombok.Data;

import java.util.List;

@Data
public class CreateStocktakeRequest {
    private Long warehouseId;
    private String stocktakeType;
    private String stocktakeMethod;
    private String remark;
    private List<Long> locationIds;
}
