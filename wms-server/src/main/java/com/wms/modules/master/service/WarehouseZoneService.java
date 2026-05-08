package com.wms.modules.master.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.wms.modules.master.mapper.WarehouseZoneMapper;
import com.wms.modules.master.model.entity.WarehouseZone;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class WarehouseZoneService {

    private final WarehouseZoneMapper warehouseZoneMapper;

    public Page<WarehouseZone> list(Page<WarehouseZone> page, Long warehouseId, String zoneCode, String zoneName) {
        LambdaQueryWrapper<WarehouseZone> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(warehouseId != null, WarehouseZone::getWarehouseId, warehouseId);
        wrapper.like(StringUtils.hasText(zoneCode), WarehouseZone::getZoneCode, zoneCode);
        wrapper.like(StringUtils.hasText(zoneName), WarehouseZone::getZoneName, zoneName);
        wrapper.orderByDesc(WarehouseZone::getCreatedAt);
        return warehouseZoneMapper.selectPage(page, wrapper);
    }

    public WarehouseZone getById(Long id) {
        return warehouseZoneMapper.selectById(id);
    }

    public void create(WarehouseZone warehouseZone) {
        warehouseZoneMapper.insert(warehouseZone);
    }

    public void update(WarehouseZone warehouseZone) {
        warehouseZoneMapper.updateById(warehouseZone);
    }

    public void delete(Long id) {
        warehouseZoneMapper.deleteById(id);
    }
}
