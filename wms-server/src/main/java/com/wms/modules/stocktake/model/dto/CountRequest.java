package com.wms.modules.stocktake.model.dto;

import lombok.Data;

import java.util.List;

@Data
public class CountRequest {
    private List<CountItemDTO> items;
}
