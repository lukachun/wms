package com.wms.modules.master.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.wms.common.result.R;
import com.wms.modules.master.model.entity.WarehouseLocation;
import com.wms.modules.master.service.WarehouseLocationService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/warehouse-locations")
@RequiredArgsConstructor
public class WarehouseLocationController {

    private final WarehouseLocationService warehouseLocationService;

    @GetMapping
    public R<Page<WarehouseLocation>> list(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) Long warehouseId,
            @RequestParam(required = false) Long zoneId,
            @RequestParam(required = false) String locationCode) {
        Page<WarehouseLocation> pageParam = new Page<>(page, size);
        Page<WarehouseLocation> result = warehouseLocationService.list(pageParam, warehouseId, zoneId, locationCode);
        return R.success(result);
    }

    @GetMapping("/{id}")
    public R<WarehouseLocation> getById(@PathVariable Long id) {
        WarehouseLocation warehouseLocation = warehouseLocationService.getById(id);
        return R.success(warehouseLocation);
    }

    @PostMapping
    public R<Void> create(@RequestBody WarehouseLocation warehouseLocation) {
        warehouseLocationService.create(warehouseLocation);
        return R.success(null);
    }

    @PutMapping("/{id}")
    public R<Void> update(@PathVariable Long id, @RequestBody WarehouseLocation warehouseLocation) {
        warehouseLocation.setId(id);
        warehouseLocationService.update(warehouseLocation);
        return R.success(null);
    }

    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        warehouseLocationService.delete(id);
        return R.success(null);
    }
}
