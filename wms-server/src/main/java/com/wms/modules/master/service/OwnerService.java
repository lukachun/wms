package com.wms.modules.master.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.wms.modules.master.mapper.OwnerMapper;
import com.wms.modules.master.model.entity.Owner;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class OwnerService {

    private final OwnerMapper ownerMapper;

    public Page<Owner> list(Page<Owner> page, String ownerCode, String ownerName) {
        LambdaQueryWrapper<Owner> wrapper = new LambdaQueryWrapper<>();
        wrapper.like(StringUtils.hasText(ownerCode), Owner::getOwnerCode, ownerCode);
        wrapper.like(StringUtils.hasText(ownerName), Owner::getOwnerName, ownerName);
        wrapper.orderByDesc(Owner::getCreatedAt);
        return ownerMapper.selectPage(page, wrapper);
    }

    public Owner getById(Long id) {
        return ownerMapper.selectById(id);
    }

    public void create(Owner owner) {
        ownerMapper.insert(owner);
    }

    public void update(Owner owner) {
        ownerMapper.updateById(owner);
    }

    public void delete(Long id) {
        ownerMapper.deleteById(id);
    }
}
