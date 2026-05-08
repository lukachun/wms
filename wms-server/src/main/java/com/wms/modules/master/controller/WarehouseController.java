package com.wms.modules.master.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.wms.common.result.R;
import com.wms.modules.master.model.entity.Warehouse;
import com.wms.modules.master.service.WarehouseService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/warehouses")
@RequiredArgsConstructor
public class WarehouseController {

    private final WarehouseService warehouseService;

    @GetMapping
    public R<Page<Warehouse>> list(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) String warehouseCode,
            @RequestParam(required = false) String warehouseName) {
        Page<Warehouse> pageParam = new Page<>(page, size);
        Page<Warehouse> result = warehouseService.list(pageParam, warehouseCode, warehouseName);
        return R.success(result);
    }

    @GetMapping("/{id}")
    public R<Warehouse> getById(@PathVariable Long id) {
        Warehouse warehouse = warehouseService.getById(id);
        return R.success(warehouse);
    }

    @PostMapping
    public R<Void> create(@RequestBody Warehouse warehouse) {
        warehouseService.create(warehouse);
        return R.success(null);
    }

    @PutMapping("/{id}")
    public R<Void> update(@PathVariable Long id, @RequestBody Warehouse warehouse) {
        warehouse.setId(id);
        warehouseService.update(warehouse);
        return R.success(null);
    }

    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        warehouseService.delete(id);
        return R.success(null);
    }
}
