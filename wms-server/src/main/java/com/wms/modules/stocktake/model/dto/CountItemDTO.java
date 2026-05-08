package com.wms.modules.stocktake.model.dto;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class CountItemDTO {
    private Long itemId;
    private BigDecimal actualQty;
}
