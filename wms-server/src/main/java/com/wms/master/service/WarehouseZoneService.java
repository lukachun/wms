package com.wms.master.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.wms.master.mapper.WarehouseLocationMapper;
import com.wms.master.mapper.WarehouseZoneMapper;
import com.wms.master.model.entity.WarehouseLocation;
import com.wms.master.model.entity.WarehouseZone;
import com.wms.shared.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class WarehouseZoneService {

    private final WarehouseZoneMapper warehouseZoneMapper;
    private final WarehouseLocationMapper warehouseLocationMapper;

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
        Long count = warehouseZoneMapper.selectCount(
            new LambdaQueryWrapper<WarehouseZone>()
                .eq(WarehouseZone::getWarehouseId, warehouseZone.getWarehouseId())
                .eq(WarehouseZone::getZoneCode, warehouseZone.getZoneCode()));
        if (count > 0) {
            throw new BusinessException(400, "同一仓库下库区编码已存在: " + warehouseZone.getZoneCode());
        }
        warehouseZoneMapper.insert(warehouseZone);
    }

    public void update(WarehouseZone warehouseZone) {
        warehouseZoneMapper.updateById(warehouseZone);
    }

    public void delete(Long id) {
        Long locationCount = warehouseLocationMapper.selectCount(
            new LambdaQueryWrapper<WarehouseLocation>()
                .eq(WarehouseLocation::getZoneId, id));
        if (locationCount > 0) {
            throw new BusinessException(400, "该库区下存在库位，无法删除");
        }
        warehouseZoneMapper.deleteById(id);
    }
}
