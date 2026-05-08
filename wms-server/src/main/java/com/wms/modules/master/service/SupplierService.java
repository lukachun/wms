package com.wms.modules.master.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.wms.modules.master.mapper.SupplierMapper;
import com.wms.modules.master.model.entity.Supplier;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class SupplierService {

    private final SupplierMapper supplierMapper;

    public Page<Supplier> list(Page<Supplier> page, String supplierCode, String supplierName) {
        LambdaQueryWrapper<Supplier> wrapper = new LambdaQueryWrapper<>();
        wrapper.like(StringUtils.hasText(supplierCode), Supplier::getSupplierCode, supplierCode);
        wrapper.like(StringUtils.hasText(supplierName), Supplier::getSupplierName, supplierName);
        wrapper.orderByDesc(Supplier::getCreatedAt);
        return supplierMapper.selectPage(page, wrapper);
    }

    public Supplier getById(Long id) {
        return supplierMapper.selectById(id);
    }

    public void create(Supplier supplier) {
        supplierMapper.insert(supplier);
    }

    public void update(Supplier supplier) {
        supplierMapper.updateById(supplier);
    }

    public void delete(Long id) {
        supplierMapper.deleteById(id);
    }
}
