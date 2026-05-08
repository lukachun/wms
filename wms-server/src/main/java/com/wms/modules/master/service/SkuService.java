package com.wms.modules.master.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.wms.modules.master.mapper.SkuMapper;
import com.wms.modules.master.model.entity.Sku;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class SkuService {

    private final SkuMapper skuMapper;

    public Page<Sku> list(Page<Sku> page, String skuCode, String skuName, String category) {
        LambdaQueryWrapper<Sku> wrapper = new LambdaQueryWrapper<>();
        wrapper.like(StringUtils.hasText(skuCode), Sku::getSkuCode, skuCode);
        wrapper.like(StringUtils.hasText(skuName), Sku::getSkuName, skuName);
        wrapper.like(StringUtils.hasText(category), Sku::getCategory, category);
        wrapper.orderByDesc(Sku::getCreatedAt);
        return skuMapper.selectPage(page, wrapper);
    }

    public Sku getById(Long id) {
        return skuMapper.selectById(id);
    }

    public void create(Sku sku) {
        skuMapper.insert(sku);
    }

    public void update(Sku sku) {
        skuMapper.updateById(sku);
    }

    public void delete(Long id) {
        skuMapper.deleteById(id);
    }
}
