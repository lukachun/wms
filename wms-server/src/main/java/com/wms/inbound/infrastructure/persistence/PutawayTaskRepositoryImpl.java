package com.wms.inbound.infrastructure.persistence;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.wms.inbound.domain.model.PutawayTask;
import com.wms.inbound.domain.model.PutawayTaskStatus;
import com.wms.inbound.domain.repository.PutawayTaskPage;
import com.wms.inbound.domain.repository.PutawayTaskRepository;
import com.wms.inbound.infrastructure.persistence.mapper.PutawayTaskMapper;
import com.wms.inbound.infrastructure.persistence.po.PutawayTaskPO;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public class PutawayTaskRepositoryImpl implements PutawayTaskRepository {

    private final PutawayTaskMapper putawayTaskMapper;

    public PutawayTaskRepositoryImpl(PutawayTaskMapper putawayTaskMapper) {
        this.putawayTaskMapper = putawayTaskMapper;
    }

    @Override
    public Optional<PutawayTask> findById(Long id) {
        PutawayTaskPO po = putawayTaskMapper.selectById(id);
        return Optional.ofNullable(po).map(this::toDomain);
    }

    @Override
    public PutawayTask save(PutawayTask task) {
        PutawayTaskPO po = toPO(task);
        if (po.getId() == null) {
            po.setCreatedAt(LocalDateTime.now());
            po.setUpdatedAt(LocalDateTime.now());
            putawayTaskMapper.insert(po);
            task.setId(po.getId());
        } else {
            po.setUpdatedAt(LocalDateTime.now());
            putawayTaskMapper.updateById(po);
        }
        return task;
    }

    @Override
    public PutawayTaskPage findByCondition(String status, int page, int size) {
        Page<PutawayTaskPO> pageParam = new Page<>(page, size);
        LambdaQueryWrapper<PutawayTaskPO> wrapper = new LambdaQueryWrapper<>();

        if (StringUtils.hasText(status)) {
            wrapper.eq(PutawayTaskPO::getStatus, status);
        }
        wrapper.orderByDesc(PutawayTaskPO::getCreatedAt);

        Page<PutawayTaskPO> result = putawayTaskMapper.selectPage(pageParam, wrapper);
        List<PutawayTask> records = result.getRecords().stream().map(this::toDomain).toList();
        return new PutawayTaskPage(records, result.getTotal());
    }

    // ======== Mapping ========

    private PutawayTask toDomain(PutawayTaskPO po) {
        return PutawayTask.reconstitute(
            po.getId(), po.getOrderId(), po.getOrderItemId(), po.getSkuId(),
            po.getQty(), po.getFromLocationId(), po.getToLocationId(),
            po.getBatchNo(), PutawayTaskStatus.valueOf(po.getStatus()),
            po.getOperatorId(), po.getCompletedAt(),
            po.getCreatedAt(), po.getUpdatedAt());
    }

    private PutawayTaskPO toPO(PutawayTask task) {
        PutawayTaskPO po = new PutawayTaskPO();
        po.setId(task.getId());
        po.setOrderId(task.getOrderId());
        po.setOrderItemId(task.getOrderItemId());
        po.setSkuId(task.getSkuId());
        po.setQty(task.getQty());
        po.setFromLocationId(task.getFromLocationId());
        po.setToLocationId(task.getToLocationId());
        po.setBatchNo(task.getBatchNo());
        po.setStatus(task.getStatus().name());
        po.setOperatorId(task.getOperatorId());
        po.setCompletedAt(task.getCompletedAt());
        po.setCreatedAt(task.getCreatedAt());
        po.setUpdatedAt(task.getUpdatedAt());
        return po;
    }
}
