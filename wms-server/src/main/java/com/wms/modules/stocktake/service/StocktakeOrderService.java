package com.wms.modules.stocktake.service;

import com.wms.modules.stocktake.model.dto.CountItemDTO;
import com.wms.modules.stocktake.model.entity.StocktakeOrder;

import java.util.List;

public interface StocktakeOrderService {

    StocktakeOrder createOrder(StocktakeOrder order, List<Long> locationIds);

    void countItems(Long orderId, List<CountItemDTO> counts);

    void reviewOrder(Long orderId, Long reviewerId);

    void adjustInventory(Long orderId, Long operatorId);

    StocktakeOrder getOrderDetail(Long orderId);
}
