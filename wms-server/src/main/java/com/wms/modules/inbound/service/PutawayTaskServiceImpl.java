package com.wms.modules.inbound.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.wms.shared.exception.BusinessException;
import com.wms.modules.inbound.mapper.InboundOrderItemMapper;
import com.wms.modules.inbound.mapper.InboundOrderMapper;
import com.wms.modules.inbound.mapper.PutawayTaskMapper;
import com.wms.modules.inbound.model.entity.InboundOrder;
import com.wms.modules.inbound.model.entity.InboundOrderItem;
import com.wms.modules.inbound.model.entity.PutawayTask;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PutawayTaskServiceImpl implements PutawayTaskService {

    private final PutawayTaskMapper putawayTaskMapper;
    private final InboundOrderItemMapper inboundOrderItemMapper;
    private final InboundOrderMapper inboundOrderMapper;

    @Override
    public Page<PutawayTask> listTasks(Page<PutawayTask> page, String status) {
        LambdaQueryWrapper<PutawayTask> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(status)) {
            wrapper.eq(PutawayTask::getStatus, status);
        }
        wrapper.orderByDesc(PutawayTask::getCreatedAt);
        return putawayTaskMapper.selectPage(page, wrapper);
    }

    @Override
    public void createTask(PutawayTask task) {
        putawayTaskMapper.insert(task);
    }

    @Override
    @Transactional
    public void confirmPutaway(Long taskId, Long toLocationId, Long operatorId) {
        PutawayTask task = putawayTaskMapper.selectById(taskId);
        if (task == null) {
            throw new BusinessException(404, "Putaway task not found");
        }
        if ("COMPLETED".equals(task.getStatus())) {
            throw new BusinessException(400, "Task is already completed");
        }

        // Update task
        task.setStatus("COMPLETED");
        task.setToLocationId(toLocationId);
        task.setOperatorId(operatorId);
        task.setCompletedAt(LocalDateTime.now());
        task.setUpdatedAt(LocalDateTime.now());
        putawayTaskMapper.updateById(task);

        // Update inbound_order_item putawayQty
        InboundOrderItem item = null;
        if (task.getOrderItemId() != null) {
            item = inboundOrderItemMapper.selectById(task.getOrderItemId());
        } else if (task.getOrderId() != null && task.getSkuId() != null) {
            item = inboundOrderItemMapper.selectOne(
                    new LambdaQueryWrapper<InboundOrderItem>()
                            .eq(InboundOrderItem::getOrderId, task.getOrderId())
                            .eq(InboundOrderItem::getSkuId, task.getSkuId())
                            .last("LIMIT 1")
            );
        }
        if (item != null) {
            item.setPutawayQty(item.getPutawayQty().add(task.getQty()));
            item.setUpdatedAt(LocalDateTime.now());
            if (item.getPutawayQty().compareTo(item.getReceivedQty()) >= 0) {
                item.setStatus("PUTAWAY");
            }
            inboundOrderItemMapper.updateById(item);
        }

        // Check if all items are fully putaway, then update order status to COMPLETED
        Long orderId = task.getOrderId();
        List<InboundOrderItem> allItems = inboundOrderItemMapper.selectList(
                new LambdaQueryWrapper<InboundOrderItem>()
                        .eq(InboundOrderItem::getOrderId, orderId)
        );

        boolean allPutaway = allItems.stream()
                .allMatch(i -> i.getPutawayQty().compareTo(i.getReceivedQty()) >= 0
                        && i.getReceivedQty().compareTo(i.getExpectedQty()) >= 0);

        if (allPutaway) {
            InboundOrder order = inboundOrderMapper.selectById(orderId);
            if (order != null) {
                order.setStatus("COMPLETED");
                order.setUpdatedAt(LocalDateTime.now());
                inboundOrderMapper.updateById(order);
            }
        }
    }
}
