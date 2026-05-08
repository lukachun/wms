package com.wms.modules.stocktake.model.dto;

import com.wms.modules.stocktake.model.entity.StocktakeOrder;
import com.wms.modules.stocktake.model.entity.StocktakeOrderItem;
import lombok.Data;

import java.util.List;

@Data
public class StocktakeOrderDetailVO {
    private StocktakeOrder order;
    private List<StocktakeOrderItem> items;
}
