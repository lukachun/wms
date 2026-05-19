package com.wms.inbound.infrastructure.persistence;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.wms.inbound.domain.model.*;
import com.wms.inbound.domain.repository.InboundOrderPage;
import com.wms.inbound.domain.repository.InboundOrderRepository;
import com.wms.inbound.infrastructure.persistence.mapper.InboundOrderItemMapper;
import com.wms.inbound.infrastructure.persistence.mapper.InboundOrderMapper;
import com.wms.inbound.infrastructure.persistence.mapper.ReceiveRecordMapper;
import com.wms.inbound.infrastructure.persistence.po.InboundOrderItemPO;
import com.wms.inbound.infrastructure.persistence.po.InboundOrderPO;
import com.wms.inbound.infrastructure.persistence.po.ReceiveRecordPO;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public class InboundOrderRepositoryImpl implements InboundOrderRepository {

    private final InboundOrderMapper orderMapper;
    private final InboundOrderItemMapper itemMapper;
    private final ReceiveRecordMapper receiveRecordMapper;

    public InboundOrderRepositoryImpl(InboundOrderMapper orderMapper,
                                      InboundOrderItemMapper itemMapper,
                                      ReceiveRecordMapper receiveRecordMapper) {
        this.orderMapper = orderMapper;
        this.itemMapper = itemMapper;
        this.receiveRecordMapper = receiveRecordMapper;
    }

    @Override
    public Optional<InboundOrder> findById(Long id) {
        InboundOrderPO po = orderMapper.selectById(id);
        if (po == null) {
            return Optional.empty();
        }
        List<InboundOrderItemPO> itemPOs = itemMapper.selectList(
            new LambdaQueryWrapper<InboundOrderItemPO>()
                .eq(InboundOrderItemPO::getOrderId, id));
        return Optional.of(toDomain(po, itemPOs));
    }

    @Override
    public InboundOrder save(InboundOrder order) {
        InboundOrderPO po = toOrderPO(order);
        if (po.getId() == null) {
            po.setCreatedAt(LocalDateTime.now());
            po.setUpdatedAt(LocalDateTime.now());
            orderMapper.insert(po);
            order.setId(po.getId());

            // Save items
            for (InboundOrderItem item : order.getItems()) {
                InboundOrderItemPO itemPO = toItemPO(item);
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

            // Update existing items
            for (InboundOrderItem item : order.getItems()) {
                if (item.getId() != null) {
                    InboundOrderItemPO itemPO = toItemPO(item);
                    itemPO.setUpdatedAt(LocalDateTime.now());
                    itemMapper.updateById(itemPO);
                }
            }
        }
        return order;
    }

    @Override
    public void saveReceiveRecord(ReceiveRecord record) {
        ReceiveRecordPO po = toReceiveRecordPO(record);
        po.setCreatedAt(LocalDateTime.now());
        receiveRecordMapper.insert(po);
        record.setId(po.getId());
    }

    @Override
    public InboundOrderPage findByCondition(String orderNo, String status, Long warehouseId, int page, int size) {
        Page<InboundOrderPO> pageParam = new Page<>(page, size);
        LambdaQueryWrapper<InboundOrderPO> wrapper = new LambdaQueryWrapper<>();

        if (StringUtils.hasText(orderNo)) {
            wrapper.like(InboundOrderPO::getOrderNo, orderNo);
        }
        if (StringUtils.hasText(status)) {
            wrapper.eq(InboundOrderPO::getStatus, status);
        }
        if (warehouseId != null) {
            wrapper.eq(InboundOrderPO::getWarehouseId, warehouseId);
        }
        wrapper.orderByDesc(InboundOrderPO::getCreatedAt);

        Page<InboundOrderPO> result = orderMapper.selectPage(pageParam, wrapper);
        List<InboundOrder> records = result.getRecords().stream()
            .map(po -> toDomain(po, List.of()))
            .toList();
        return new InboundOrderPage(records, result.getTotal());
    }

    // ======== Mapping ========

    private InboundOrder toDomain(InboundOrderPO po, List<InboundOrderItemPO> itemPOs) {
        List<InboundOrderItem> items = itemPOs.stream().map(this::toItemDomain).toList();
        return InboundOrder.reconstitute(
            po.getId(), po.getOrderNo(), po.getBizType(),
            po.getWarehouseId(), po.getOwnerId(), po.getSupplierId(),
            po.getExpectedArrivalDate(), InboundOrderStatus.valueOf(po.getStatus()),
            po.getRemark(), po.getDeleted(),
            po.getCreatedAt(), po.getUpdatedAt(), items);
    }

    private InboundOrderItem toItemDomain(InboundOrderItemPO po) {
        return InboundOrderItem.reconstitute(
            po.getId(), po.getOrderId(), po.getSkuId(),
            po.getExpectedQty(), po.getReceivedQty(), po.getPutawayQty(),
            po.getBatchNo(), po.getProductionDate(), po.getExpiryDate(), po.getStatus());
    }

    private InboundOrderPO toOrderPO(InboundOrder order) {
        InboundOrderPO po = new InboundOrderPO();
        po.setId(order.getId());
        po.setOrderNo(order.getOrderNo());
        po.setBizType(order.getBizType());
        po.setWarehouseId(order.getWarehouseId());
        po.setOwnerId(order.getOwnerId());
        po.setSupplierId(order.getSupplierId());
        po.setExpectedArrivalDate(order.getExpectedArrivalDate());
        po.setStatus(order.getStatus().name());
        po.setRemark(order.getRemark());
        po.setDeleted(order.getDeleted());
        po.setCreatedAt(order.getCreatedAt());
        po.setUpdatedAt(order.getUpdatedAt());
        return po;
    }

    private InboundOrderItemPO toItemPO(InboundOrderItem item) {
        InboundOrderItemPO po = new InboundOrderItemPO();
        po.setId(item.getId());
        po.setOrderId(item.getOrderId());
        po.setSkuId(item.getSkuId());
        po.setExpectedQty(item.getExpectedQty());
        po.setReceivedQty(item.getReceivedQty());
        po.setPutawayQty(item.getPutawayQty());
        po.setBatchNo(item.getBatchNo());
        po.setProductionDate(item.getProductionDate());
        po.setExpiryDate(item.getExpiryDate());
        po.setStatus(item.getStatus());
        return po;
    }

    private ReceiveRecordPO toReceiveRecordPO(ReceiveRecord record) {
        ReceiveRecordPO po = new ReceiveRecordPO();
        po.setId(record.getId());
        po.setOrderId(record.getOrderId());
        po.setOrderItemId(record.getOrderItemId());
        po.setSkuId(record.getSkuId());
        po.setQty(record.getQty());
        po.setBatchNo(record.getBatchNo());
        po.setProductionDate(record.getProductionDate());
        po.setExpiryDate(record.getExpiryDate());
        po.setOperatorId(record.getOperatorId());
        po.setReceiveTime(record.getReceiveTime());
        return po;
    }
}
