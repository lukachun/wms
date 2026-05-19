package com.wms.modules.inbound.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.wms.shared.exception.BusinessException;
import com.wms.modules.inbound.mapper.InboundOrderItemMapper;
import com.wms.modules.inbound.mapper.InboundOrderMapper;
import com.wms.modules.inbound.mapper.PutawayTaskMapper;
import com.wms.modules.inbound.mapper.ReceiveRecordMapper;
import com.wms.modules.inbound.model.entity.InboundOrder;
import com.wms.modules.inbound.model.entity.InboundOrderItem;
import com.wms.modules.inbound.model.entity.PutawayTask;
import com.wms.modules.inbound.model.entity.ReceiveRecord;
import com.wms.modules.inbound.model.vo.InboundOrderDetailVO;
import com.wms.inventory.application.InventoryApplicationService;
import com.wms.inventory.application.dto.AddStockCommand;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Random;

@Service
@RequiredArgsConstructor
public class InboundOrderServiceImpl implements InboundOrderService {

    private final InboundOrderMapper inboundOrderMapper;
    private final InboundOrderItemMapper inboundOrderItemMapper;
    private final ReceiveRecordMapper receiveRecordMapper;
    private final PutawayTaskMapper putawayTaskMapper;
    private final InventoryApplicationService inventoryAppService;

    @Override
    @Transactional
    public void createOrder(InboundOrder order, List<InboundOrderItem> items) {
        // Generate order number: IN + yyyyMMddHHmmss + 4-digit random
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        String random = String.format("%04d", new Random().nextInt(10000));
        order.setOrderNo("IN" + timestamp + random);
        order.setStatus("NEW");
        order.setDeleted(0);
        order.setCreatedAt(LocalDateTime.now());
        order.setUpdatedAt(LocalDateTime.now());

        inboundOrderMapper.insert(order);

        for (InboundOrderItem item : items) {
            item.setOrderId(order.getId());
            item.setReceivedQty(BigDecimal.ZERO);
            item.setPutawayQty(BigDecimal.ZERO);
            item.setStatus("PENDING");
            item.setCreatedAt(LocalDateTime.now());
            item.setUpdatedAt(LocalDateTime.now());
            inboundOrderItemMapper.insert(item);
        }
    }

    @Override
    @Transactional
    public void receive(Long orderId, Long itemId, BigDecimal qty, String batchNo,
                        LocalDate productionDate, LocalDate expiryDate, Long operatorId) {
        InboundOrder order = inboundOrderMapper.selectById(orderId);
        if (order == null) {
            throw new BusinessException(404, "Inbound order not found");
        }
        if ("CANCELLED".equals(order.getStatus()) || "COMPLETED".equals(order.getStatus())) {
            throw new BusinessException(400, "Order cannot be received in current status: " + order.getStatus());
        }

        InboundOrderItem item = inboundOrderItemMapper.selectById(itemId);
        if (item == null || !item.getOrderId().equals(orderId)) {
            throw new BusinessException(404, "Order item not found");
        }

        // Validate qty doesn't exceed remaining expected
        BigDecimal remaining = item.getExpectedQty().subtract(item.getReceivedQty());
        if (qty.compareTo(remaining) > 0) {
            throw new BusinessException(400, "Receive qty exceeds remaining expected qty. Remaining: " + remaining);
        }

        // Create ReceiveRecord
        ReceiveRecord record = new ReceiveRecord();
        record.setOrderId(orderId);
        record.setOrderItemId(itemId);
        record.setSkuId(item.getSkuId());
        record.setQty(qty);
        record.setBatchNo(batchNo);
        record.setProductionDate(productionDate);
        record.setExpiryDate(expiryDate);
        record.setOperatorId(operatorId);
        record.setReceiveTime(LocalDateTime.now());
        record.setCreatedAt(LocalDateTime.now());
        receiveRecordMapper.insert(record);

        // Update item receivedQty
        item.setReceivedQty(item.getReceivedQty().add(qty));
        item.setUpdatedAt(LocalDateTime.now());

        // Call InventoryApplicationService.addStock
        // Use first warehouse location as default staging location for receipt
        // In production, this would be assigned during putaway planning
        Long defaultLocationId = 1L;
        inventoryAppService.addStock(new AddStockCommand(
                order.getWarehouseId(),
                order.getOwnerId(),
                item.getSkuId(),
                defaultLocationId,
                batchNo,
                qty,
                "INBOUND",
                order.getOrderNo(),
                operatorId
        ));

        // Create PutawayTask
        PutawayTask putawayTask = new PutawayTask();
        putawayTask.setOrderId(orderId);
        putawayTask.setOrderItemId(itemId);
        putawayTask.setSkuId(item.getSkuId());
        putawayTask.setQty(qty);
        putawayTask.setBatchNo(batchNo);
        putawayTask.setStatus("PENDING");
        putawayTask.setOperatorId(operatorId);
        putawayTask.setCreatedAt(LocalDateTime.now());
        putawayTask.setUpdatedAt(LocalDateTime.now());
        putawayTaskMapper.insert(putawayTask);

        // Update item status
        if (item.getReceivedQty().compareTo(item.getExpectedQty()) >= 0) {
            item.setStatus("RECEIVED");
        } else {
            item.setStatus("PARTIAL_RECEIVED");
        }
        inboundOrderItemMapper.updateById(item);

        // Update order status - check if all items are fully received
        updateOrderStatus(orderId);
    }

    @Override
    public InboundOrderDetailVO getOrderDetail(Long orderId) {
        InboundOrder order = inboundOrderMapper.selectById(orderId);
        if (order == null) {
            throw new BusinessException(404, "Inbound order not found");
        }

        List<InboundOrderItem> items = inboundOrderItemMapper.selectList(
                new LambdaQueryWrapper<InboundOrderItem>()
                        .eq(InboundOrderItem::getOrderId, orderId)
        );

        InboundOrderDetailVO vo = new InboundOrderDetailVO();
        vo.setOrder(order);
        vo.setItems(items);
        return vo;
    }

    @Override
    @Transactional
    public void cancelOrder(Long orderId) {
        InboundOrder order = inboundOrderMapper.selectById(orderId);
        if (order == null) {
            throw new BusinessException(404, "Inbound order not found");
        }
        if (!"NEW".equals(order.getStatus())) {
            throw new BusinessException(400, "Only orders with status NEW can be cancelled");
        }
        order.setStatus("CANCELLED");
        order.setUpdatedAt(LocalDateTime.now());
        inboundOrderMapper.updateById(order);
    }

    @Override
    public Page<InboundOrder> listOrders(Page<InboundOrder> page, String orderNo, String status, Long warehouseId) {
        LambdaQueryWrapper<InboundOrder> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(orderNo)) {
            wrapper.like(InboundOrder::getOrderNo, orderNo);
        }
        if (StringUtils.hasText(status)) {
            wrapper.eq(InboundOrder::getStatus, status);
        }
        if (warehouseId != null) {
            wrapper.eq(InboundOrder::getWarehouseId, warehouseId);
        }
        wrapper.orderByDesc(InboundOrder::getCreatedAt);
        return inboundOrderMapper.selectPage(page, wrapper);
    }

    private void updateOrderStatus(Long orderId) {
        List<InboundOrderItem> allItems = inboundOrderItemMapper.selectList(
                new LambdaQueryWrapper<InboundOrderItem>()
                        .eq(InboundOrderItem::getOrderId, orderId)
        );

        boolean allReceived = allItems.stream()
                .allMatch(i -> i.getReceivedQty().compareTo(i.getExpectedQty()) >= 0);

        InboundOrder order = inboundOrderMapper.selectById(orderId);
        if (allReceived) {
            order.setStatus("RECEIVED");
        } else {
            order.setStatus("PARTIAL_RECEIVED");
        }
        order.setUpdatedAt(LocalDateTime.now());
        inboundOrderMapper.updateById(order);
    }
}
