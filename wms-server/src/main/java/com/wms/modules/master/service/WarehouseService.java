package com.wms.modules.master.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.wms.modules.master.mapper.WarehouseMapper;
import com.wms.modules.master.model.entity.Warehouse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class WarehouseService {

    private final WarehouseMapper warehouseMapper;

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
        warehouseMapper.insert(warehouse);
    }

    public void update(Warehouse warehouse) {
        warehouseMapper.updateById(warehouse);
    }

    public void delete(Long id) {
        warehouseMapper.deleteById(id);
    }
}
