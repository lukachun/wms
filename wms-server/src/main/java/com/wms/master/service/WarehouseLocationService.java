package com.wms.master.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.wms.master.mapper.WarehouseLocationMapper;
import com.wms.master.model.entity.WarehouseLocation;
import com.wms.shared.exception.BusinessException;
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
        Long count = warehouseLocationMapper.selectCount(
            new LambdaQueryWrapper<WarehouseLocation>()
                .eq(WarehouseLocation::getWarehouseId, warehouseLocation.getWarehouseId())
                .eq(WarehouseLocation::getLocationCode, warehouseLocation.getLocationCode()));
        if (count > 0) {
            throw new BusinessException(400, "同一仓库下库位编码已存在: " + warehouseLocation.getLocationCode());
        }
        warehouseLocationMapper.insert(warehouseLocation);
    }

    public void update(WarehouseLocation warehouseLocation) {
        warehouseLocationMapper.updateById(warehouseLocation);
    }

    public void delete(Long id) {
        warehouseLocationMapper.deleteById(id);
    }
}
