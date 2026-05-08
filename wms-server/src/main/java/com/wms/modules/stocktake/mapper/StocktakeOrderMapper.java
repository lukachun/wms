package com.wms.modules.stocktake.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.wms.modules.stocktake.model.entity.StocktakeOrder;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface StocktakeOrderMapper extends BaseMapper<StocktakeOrder> {
}
