package com.wms.stocktake.domain.repository;

import com.wms.stocktake.domain.model.StocktakeOrder;
import java.util.List;

public record StocktakeOrderPage(List<StocktakeOrder> records, long total) {}
