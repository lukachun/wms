package com.wms.modules.stocktake.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.wms.modules.stocktake.model.entity.StocktakeOrderItem;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface StocktakeOrderItemMapper extends BaseMapper<StocktakeOrderItem> {
}
