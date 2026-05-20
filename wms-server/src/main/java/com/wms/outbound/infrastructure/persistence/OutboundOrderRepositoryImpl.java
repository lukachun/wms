package com.wms.outbound.infrastructure.persistence;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.wms.outbound.domain.model.*;
import com.wms.outbound.domain.repository.OutboundOrderPage;
import com.wms.outbound.domain.repository.OutboundOrderRepository;
import com.wms.outbound.infrastructure.persistence.mapper.OutboundOrderItemMapper;
import com.wms.outbound.infrastructure.persistence.mapper.OutboundOrderMapper;
import com.wms.outbound.infrastructure.persistence.po.OutboundOrderItemPO;
import com.wms.outbound.infrastructure.persistence.po.OutboundOrderPO;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public class OutboundOrderRepositoryImpl implements OutboundOrderRepository {

    private final OutboundOrderMapper orderMapper;
    private final OutboundOrderItemMapper itemMapper;

    public OutboundOrderRepositoryImpl(OutboundOrderMapper orderMapper,
                                        OutboundOrderItemMapper itemMapper) {
        this.orderMapper = orderMapper;
        this.itemMapper = itemMapper;
    }

    @Override
    public Optional<OutboundOrder> findById(Long id) {
        OutboundOrderPO po = orderMapper.selectById(id);
        if (po == null) {
            return Optional.empty();
        }
        List<OutboundOrderItemPO> itemPOs = itemMapper.selectList(
            new LambdaQueryWrapper<OutboundOrderItemPO>()
                .eq(OutboundOrderItemPO::getOrderId, id));
        return Optional.of(toDomain(po, itemPOs));
    }

    @Override
    public OutboundOrder save(OutboundOrder order) {
        OutboundOrderPO po = toOrderPO(order);
        if (po.getId() == null) {
            po.setCreatedAt(LocalDateTime.now());
            po.setUpdatedAt(LocalDateTime.now());
            orderMapper.insert(po);
            order.setId(po.getId());

            // Save items
            for (OutboundOrderItem item : order.getItems()) {
                OutboundOrderItemPO itemPO = toItemPO(item);
                itemPO.setOrderId(po.getId());
                itemPO.setCreatedAt(LocalDateTime.now());
                itemPO.setUpdatedAt(LocalDateTime.now());
                itemMapper.insert(itemPO);
                item.setId(itemPO.getId());
                item.setOrderId(po.getId());
            }
        } else {
            po.setUpdatedAt(LocalDateTime.now());
            orderMapper.updateById(po);

            // Update items
            for (OutboundOrderItem item : order.getItems()) {
                OutboundOrderItemPO itemPO = toItemPO(item);
                itemPO.setOrderId(po.getId());
                itemPO.setUpdatedAt(LocalDateTime.now());
                if (itemPO.getId() == null) {
                    itemPO.setCreatedAt(LocalDateTime.now());
                    itemMapper.insert(itemPO);
                    item.setId(itemPO.getId());
                    item.setOrderId(po.getId());
                } else {
                    itemMapper.updateById(itemPO);
                }
            }
        }
        return order;
    }

    @Override
    public OutboundOrderPage findByCondition(String orderNo, String status, Long warehouseId, int page, int size) {
        Page<OutboundOrderPO> pageParam = new Page<>(page, size);
        LambdaQueryWrapper<OutboundOrderPO> wrapper = new LambdaQueryWrapper<OutboundOrderPO>()
            .like(StringUtils.hasText(orderNo), OutboundOrderPO::getOrderNo, orderNo)
            .eq(StringUtils.hasText(status), OutboundOrderPO::getStatus, status)
            .eq(warehouseId != null, OutboundOrderPO::getWarehouseId, warehouseId)
            .orderByDesc(OutboundOrderPO::getCreatedAt);

        Page<OutboundOrderPO> result = orderMapper.selectPage(pageParam, wrapper);
        List<OutboundOrder> records = result.getRecords().stream()
            .map(po -> toDomain(po, List.of()))
            .toList();
        return new OutboundOrderPage(records, result.getTotal());
    }

    // ======== Mapping ========

    private OutboundOrder toDomain(OutboundOrderPO po, List<OutboundOrderItemPO> itemPOs) {
        List<OutboundOrderItem> items = itemPOs.stream().map(this::toItemDomain).toList();
        return OutboundOrder.reconstitute(
            po.getId(), po.getOrderNo(), po.getBizType(),
            po.getWarehouseId(), po.getOwnerId(), po.getCustomerId(),
            OutboundOrderStatus.valueOf(po.getStatus()), po.getRemark(),
            po.getDeleted(), po.getCreatedAt(), po.getUpdatedAt(), items);
    }

    private OutboundOrderItem toItemDomain(OutboundOrderItemPO po) {
        return OutboundOrderItem.reconstitute(
            po.getId(), po.getOrderId(), po.getSkuId(),
            po.getRequiredQty(),
            po.getAllocatedQty() != null ? po.getAllocatedQty() : BigDecimal.ZERO,
            po.getPickedQty() != null ? po.getPickedQty() : BigDecimal.ZERO,
            po.getBatchNo(), po.getStatus());
    }

    private OutboundOrderPO toOrderPO(OutboundOrder order) {
        OutboundOrderPO po = new OutboundOrderPO();
        po.setId(order.getId());
        po.setOrderNo(order.getOrderNo());
        po.setBizType(order.getBizType());
        po.setWarehouseId(order.getWarehouseId());
        po.setOwnerId(order.getOwnerId());
        po.setCustomerId(order.getCustomerId());
        po.setStatus(order.getStatus().name());
        po.setRemark(order.getRemark());
        po.setDeleted(order.getDeleted());
        po.setCreatedAt(order.getCreatedAt());
        po.setUpdatedAt(order.getUpdatedAt());
        return po;
    }

    private OutboundOrderItemPO toItemPO(OutboundOrderItem item) {
        OutboundOrderItemPO po = new OutboundOrderItemPO();
        po.setId(item.getId());
        po.setOrderId(item.getOrderId());
        po.setSkuId(item.getSkuId());
        po.setRequiredQty(item.getRequiredQty());
        po.setAllocatedQty(item.getAllocatedQty());
        po.setPickedQty(item.getPickedQty());
        po.setBatchNo(item.getBatchNo());
        po.setStatus(item.getStatus());
        return po;
    }
}
