package com.wms.modules.master.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.wms.modules.master.mapper.WarehouseLocationMapper;
import com.wms.modules.master.model.entity.WarehouseLocation;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class WarehouseLocationService {

    private final WarehouseLocationMapper warehouseLocationMapper;

    public Page<WarehouseLocation> list(Page<WarehouseLocation> page, Long warehouseId, Long zoneId, String locationCode) {
        LambdaQueryWrapper<WarehouseLocation> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(warehouseId != null, WarehouseLocation::getWarehouseId, warehouseId);
        wrapper.eq(zoneId != null, WarehouseLocation::getZoneId, zoneId);
        wrapper.like(StringUtils.hasText(locationCode), WarehouseLocation::getLocationCode, locationCode);
        wrapper.orderByDesc(WarehouseLocation::getCreatedAt);
        return warehouseLocationMapper.selectPage(page, wrapper);
    }

    public WarehouseLocation getById(Long id) {
        return warehouseLocationMapper.selectById(id);
    }

    public void create(WarehouseLocation warehouseLocation) {
        warehouseLocationMapper.insert(warehouseLocation);
    }

    public void update(WarehouseLocation warehouseLocation) {
        warehouseLocationMapper.updateById(warehouseLocation);
    }

    public void delete(Long id) {
        warehouseLocationMapper.deleteById(id);
    }
}
