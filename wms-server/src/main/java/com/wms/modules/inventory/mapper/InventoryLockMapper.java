package com.wms.modules.inventory.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.wms.modules.inventory.model.entity.InventoryLock;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface InventoryLockMapper extends BaseMapper<InventoryLock> {
}
