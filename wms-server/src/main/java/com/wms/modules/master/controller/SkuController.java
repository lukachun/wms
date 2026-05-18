package com.wms.modules.master.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.wms.shared.result.R;
import com.wms.modules.master.model.entity.Sku;
import com.wms.modules.master.service.SkuService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/skus")
@RequiredArgsConstructor
public class SkuController {

    private final SkuService skuService;

    @GetMapping
    public R<Page<Sku>> list(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) String skuCode,
            @RequestParam(required = false) String skuName,
            @RequestParam(required = false) String category) {
        Page<Sku> pageParam = new Page<>(page, size);
        Page<Sku> result = skuService.list(pageParam, skuCode, skuName, category);
        return R.success(result);
    }

    @GetMapping("/{id}")
    public R<Sku> getById(@PathVariable Long id) {
        Sku sku = skuService.getById(id);
        return R.success(sku);
    }

    @PostMapping
    public R<Void> create(@RequestBody Sku sku) {
        skuService.create(sku);
        return R.success(null);
    }

    @PutMapping("/{id}")
    public R<Void> update(@PathVariable Long id, @RequestBody Sku sku) {
        sku.setId(id);
        skuService.update(sku);
        return R.success(null);
    }

    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        skuService.delete(id);
        return R.success(null);
    }
}
