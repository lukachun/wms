package com.wms.stocktake.domain.repository;

import com.wms.stocktake.domain.model.StocktakeOrder;

import java.util.Optional;

public interface StocktakeOrderRepository {
    Optional<StocktakeOrder> findById(Long id);
    StocktakeOrder save(StocktakeOrder order);
    StocktakeOrderPage findByCondition(String orderNo, String status, Long warehouseId, int page, int size);
}
