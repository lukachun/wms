package com.wms.master.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.wms.master.mapper.WarehouseLocationMapper;
import com.wms.master.mapper.WarehouseMapper;
import com.wms.master.mapper.WarehouseZoneMapper;
import com.wms.master.model.entity.Warehouse;
import com.wms.master.model.entity.WarehouseLocation;
import com.wms.master.model.entity.WarehouseZone;
import com.wms.shared.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class WarehouseService {

    private final WarehouseMapper warehouseMapper;
    private final WarehouseZoneMapper warehouseZoneMapper;
    private final WarehouseLocationMapper warehouseLocationMapper;

    public Page<Warehouse> list(Page<Warehouse> page, String warehouseCode, String warehouseName) {
        LambdaQueryWrapper<Warehouse> wrapper = new LambdaQueryWrapper<>();
        wrapper.like(StringUtils.hasText(warehouseCode), Warehouse::getWarehouseCode, warehouseCode);
        wrapper.like(StringUtils.hasText(warehouseName), Warehouse::getWarehouseName, warehouseName);
        wrapper.orderByDesc(Warehouse::getCreatedAt);
        return warehouseMapper.selectPage(page, wrapper);
    }

    public Warehouse getById(Long id) {
        return warehouseMapper.selectById(id);
    }

    public void create(Warehouse warehouse) {
        Long count = warehouseMapper.selectCount(
            new LambdaQueryWrapper<Warehouse>()
                .eq(Warehouse::getWarehouseCode, warehouse.getWarehouseCode()));
        if (count > 0) {
            throw new BusinessException(400, "仓库编码已存在: " + warehouse.getWarehouseCode());
        }
        warehouseMapper.insert(warehouse);
    }

    public void update(Warehouse warehouse) {
        warehouseMapper.updateById(warehouse);
    }

    public void delete(Long id) {
        Long zoneCount = warehouseZoneMapper.selectCount(
            new LambdaQueryWrapper<WarehouseZone>()
                .eq(WarehouseZone::getWarehouseId, id));
        if (zoneCount > 0) {
            throw new BusinessException(400, "该仓库下存在库区，无法删除");
        }
        Long locationCount = warehouseLocationMapper.selectCount(
            new LambdaQueryWrapper<WarehouseLocation>()
                .eq(WarehouseLocation::getWarehouseId, id));
        if (locationCount > 0) {
            throw new BusinessException(400, "该仓库下存在库位，无法删除");
        }
        warehouseMapper.deleteById(id);
    }
}
