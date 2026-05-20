package com.wms.stocktake.infrastructure.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.wms.stocktake.infrastructure.persistence.po.StocktakeOrderItemPO;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface StocktakeOrderItemMapper extends BaseMapper<StocktakeOrderItemPO> {
}
