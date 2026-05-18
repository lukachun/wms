package com.wms.modules.master.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.wms.shared.result.R;
import com.wms.modules.master.model.entity.Supplier;
import com.wms.modules.master.service.SupplierService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/suppliers")
@RequiredArgsConstructor
public class SupplierController {

    private final SupplierService supplierService;

    @GetMapping
    public R<Page<Supplier>> list(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) String supplierCode,
            @RequestParam(required = false) String supplierName) {
        Page<Supplier> pageParam = new Page<>(page, size);
        Page<Supplier> result = supplierService.list(pageParam, supplierCode, supplierName);
        return R.success(result);
    }

    @GetMapping("/{id}")
    public R<Supplier> getById(@PathVariable Long id) {
        Supplier supplier = supplierService.getById(id);
        return R.success(supplier);
    }

    @PostMapping
    public R<Void> create(@RequestBody Supplier supplier) {
        supplierService.create(supplier);
        return R.success(null);
    }

    @PutMapping("/{id}")
    public R<Void> update(@PathVariable Long id, @RequestBody Supplier supplier) {
        supplier.setId(id);
        supplierService.update(supplier);
        return R.success(null);
    }

    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        supplierService.delete(id);
        return R.success(null);
    }
}
