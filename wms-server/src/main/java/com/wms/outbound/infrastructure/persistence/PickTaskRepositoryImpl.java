package com.wms.outbound.infrastructure.persistence;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.wms.outbound.domain.model.PickTask;
import com.wms.outbound.domain.model.PickTaskStatus;
import com.wms.outbound.domain.repository.PickTaskPage;
import com.wms.outbound.domain.repository.PickTaskRepository;
import com.wms.outbound.infrastructure.persistence.mapper.PickTaskMapper;
import com.wms.outbound.infrastructure.persistence.po.PickTaskPO;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public class PickTaskRepositoryImpl implements PickTaskRepository {

    private final PickTaskMapper pickTaskMapper;

    public PickTaskRepositoryImpl(PickTaskMapper pickTaskMapper) {
        this.pickTaskMapper = pickTaskMapper;
    }

    @Override
    public Optional<PickTask> findById(Long id) {
        PickTaskPO po = pickTaskMapper.selectById(id);
        return Optional.ofNullable(po).map(this::toDomain);
    }

    @Override
    public PickTask save(PickTask task) {
        PickTaskPO po = toPO(task);
        if (po.getId() == null) {
            po.setCreatedAt(LocalDateTime.now());
            po.setUpdatedAt(LocalDateTime.now());
            pickTaskMapper.insert(po);
            task.setId(po.getId());
        } else {
            po.setUpdatedAt(LocalDateTime.now());
            pickTaskMapper.updateById(po);
        }
        return task;
    }

    @Override
    public List<PickTask> findByOrderId(Long orderId) {
        List<PickTaskPO> list = pickTaskMapper.selectList(
            new LambdaQueryWrapper<PickTaskPO>()
                .eq(PickTaskPO::getOrderId, orderId));
        return list.stream().map(this::toDomain).toList();
    }

    @Override
    public List<PickTask> findByOrderIdAndStatus(Long orderId, String status) {
        List<PickTaskPO> list = pickTaskMapper.selectList(
            new LambdaQueryWrapper<PickTaskPO>()
                .eq(PickTaskPO::getOrderId, orderId)
                .eq(PickTaskPO::getStatus, status));
        return list.stream().map(this::toDomain).toList();
    }

    @Override
    public long countByOrderIdAndStatusNot(Long orderId, String status) {
        return pickTaskMapper.selectCount(
            new LambdaQueryWrapper<PickTaskPO>()
                .eq(PickTaskPO::getOrderId, orderId)
                .ne(PickTaskPO::getStatus, status));
    }

    @Override
    public PickTaskPage findByCondition(String status, Long orderId, int page, int size) {
        Page<PickTaskPO> pageParam = new Page<>(page, size);
        LambdaQueryWrapper<PickTaskPO> wrapper = new LambdaQueryWrapper<PickTaskPO>()
            .eq(StringUtils.hasText(status), PickTaskPO::getStatus, status)
            .eq(orderId != null, PickTaskPO::getOrderId, orderId)
            .orderByDesc(PickTaskPO::getCreatedAt);

        Page<PickTaskPO> result = pickTaskMapper.selectPage(pageParam, wrapper);
        List<PickTask> records = result.getRecords().stream().map(this::toDomain).toList();
        return new PickTaskPage(records, result.getTotal());
    }

    // ======== Mapping ========

    private PickTask toDomain(PickTaskPO po) {
        return PickTask.reconstitute(
            po.getId(), po.getOrderId(), po.getOrderItemId(), po.getSkuId(),
            po.getLocationId(), po.getBatchNo(), po.getRequiredQty(),
            po.getPickedQty() != null ? po.getPickedQty() : BigDecimal.ZERO,
            PickTaskStatus.valueOf(po.getStatus()), po.getOperatorId(),
            po.getCompletedAt(), po.getCreatedAt(), po.getUpdatedAt());
    }

    private PickTaskPO toPO(PickTask task) {
        PickTaskPO po = new PickTaskPO();
        po.setId(task.getId());
        po.setOrderId(task.getOrderId());
        po.setOrderItemId(task.getOrderItemId());
        po.setSkuId(task.getSkuId());
        po.setLocationId(task.getLocationId());
        po.setBatchNo(task.getBatchNo());
        po.setRequiredQty(task.getRequiredQty());
        po.setPickedQty(task.getPickedQty());
        po.setStatus(task.getStatus().name());
        po.setOperatorId(task.getOperatorId());
        po.setCompletedAt(task.getCompletedAt());
        po.setCreatedAt(task.getCreatedAt());
        po.setUpdatedAt(task.getUpdatedAt());
        return po;
    }
}
