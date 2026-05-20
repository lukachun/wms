package com.wms.master.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.wms.master.mapper.OwnerMapper;
import com.wms.master.model.entity.Owner;
import com.wms.shared.exception.BusinessException;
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
        Long count = ownerMapper.selectCount(
            new LambdaQueryWrapper<Owner>()
                .eq(Owner::getOwnerCode, owner.getOwnerCode()));
        if (count > 0) {
            throw new BusinessException(400, "货主编码已存在: " + owner.getOwnerCode());
        }
        ownerMapper.insert(owner);
    }

    public void update(Owner owner) {
        ownerMapper.updateById(owner);
    }

    public void delete(Long id) {
        ownerMapper.deleteById(id);
    }
}
