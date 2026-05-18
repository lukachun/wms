package com.wms.modules.master.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.wms.shared.result.R;
import com.wms.modules.master.model.entity.Owner;
import com.wms.modules.master.service.OwnerService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/owners")
@RequiredArgsConstructor
public class OwnerController {

    private final OwnerService ownerService;

    @GetMapping
    public R<Page<Owner>> list(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) String ownerCode,
            @RequestParam(required = false) String ownerName) {
        Page<Owner> pageParam = new Page<>(page, size);
        Page<Owner> result = ownerService.list(pageParam, ownerCode, ownerName);
        return R.success(result);
    }

    @GetMapping("/{id}")
    public R<Owner> getById(@PathVariable Long id) {
        Owner owner = ownerService.getById(id);
        return R.success(owner);
    }

    @PostMapping
    public R<Void> create(@RequestBody Owner owner) {
        ownerService.create(owner);
        return R.success(null);
    }

    @PutMapping("/{id}")
    public R<Void> update(@PathVariable Long id, @RequestBody Owner owner) {
        owner.setId(id);
        ownerService.update(owner);
        return R.success(null);
    }

    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        ownerService.delete(id);
        return R.success(null);
    }
}
