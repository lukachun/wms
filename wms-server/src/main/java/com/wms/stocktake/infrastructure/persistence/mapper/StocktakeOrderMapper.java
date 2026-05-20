package com.wms.stocktake.infrastructure.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.wms.stocktake.infrastructure.persistence.po.StocktakeOrderPO;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface StocktakeOrderMapper extends BaseMapper<StocktakeOrderPO> {
}
