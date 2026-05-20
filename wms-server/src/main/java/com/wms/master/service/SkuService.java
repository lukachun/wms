package com.wms.master.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.wms.master.mapper.SkuMapper;
import com.wms.master.model.entity.Sku;
import com.wms.shared.exception.BusinessException;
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
        Long count = skuMapper.selectCount(
            new LambdaQueryWrapper<Sku>()
                .eq(Sku::getSkuCode, sku.getSkuCode()));
        if (count > 0) {
            throw new BusinessException(400, "SKU编码已存在: " + sku.getSkuCode());
        }
        skuMapper.insert(sku);
    }

    public void update(Sku sku) {
        skuMapper.updateById(sku);
    }

    public void delete(Long id) {
        skuMapper.deleteById(id);
    }
}
