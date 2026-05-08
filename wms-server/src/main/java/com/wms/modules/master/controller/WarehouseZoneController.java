package com.wms.modules.master.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.wms.common.result.R;
import com.wms.modules.master.model.entity.WarehouseZone;
import com.wms.modules.master.service.WarehouseZoneService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/warehouse-zones")
@RequiredArgsConstructor
public class WarehouseZoneController {

    private final WarehouseZoneService warehouseZoneService;

    @GetMapping
    public R<Page<WarehouseZone>> list(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) Long warehouseId,
            @RequestParam(required = false) String zoneCode,
            @RequestParam(required = false) String zoneName) {
        Page<WarehouseZone> pageParam = new Page<>(page, size);
        Page<WarehouseZone> result = warehouseZoneService.list(pageParam, warehouseId, zoneCode, zoneName);
        return R.success(result);
    }

    @GetMapping("/{id}")
    public R<WarehouseZone> getById(@PathVariable Long id) {
        WarehouseZone warehouseZone = warehouseZoneService.getById(id);
        return R.success(warehouseZone);
    }

    @PostMapping
    public R<Void> create(@RequestBody WarehouseZone warehouseZone) {
        warehouseZoneService.create(warehouseZone);
        return R.success(null);
    }

    @PutMapping("/{id}")
    public R<Void> update(@PathVariable Long id, @RequestBody WarehouseZone warehouseZone) {
        warehouseZone.setId(id);
        warehouseZoneService.update(warehouseZone);
        return R.success(null);
    }

    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        warehouseZoneService.delete(id);
        return R.success(null);
    }
}
