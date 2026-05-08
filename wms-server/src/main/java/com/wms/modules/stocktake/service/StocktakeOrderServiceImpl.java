package com.wms.modules.stocktake.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.wms.common.exception.BusinessException;
import com.wms.modules.inventory.mapper.InventoryMapper;
import com.wms.modules.inventory.model.entity.Inventory;
import com.wms.modules.inventory.service.InventoryService;
import com.wms.modules.stocktake.mapper.StocktakeOrderItemMapper;
import com.wms.modules.stocktake.mapper.StocktakeOrderMapper;
import com.wms.modules.stocktake.model.dto.CountItemDTO;
import com.wms.modules.stocktake.model.entity.StocktakeOrder;
import com.wms.modules.stocktake.model.entity.StocktakeOrderItem;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Random;

@Service
@RequiredArgsConstructor
public class StocktakeOrderServiceImpl implements StocktakeOrderService {

    private final StocktakeOrderMapper stocktakeOrderMapper;
    private final StocktakeOrderItemMapper stocktakeOrderItemMapper;
    private final InventoryMapper inventoryMapper;
    private final InventoryService inventoryService;

    private static final String STATUS_CREATED = "CREATED";
    private static final String STATUS_COUNTED = "COUNTED";
    private static final String STATUS_PENDING_REVIEW = "PENDING_REVIEW";
    private static final String STATUS_REVIEWED = "REVIEWED";
    private static final String STATUS_COMPLETED = "COMPLETED";

    @Override
    @Transactional
    public StocktakeOrder createOrder(StocktakeOrder order, List<Long> locationIds) {
        // Generate order number: ST + yyyyMMddHHmmss + 4-digit random
        String orderNo = "ST" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"))
                + String.format("%04d", new Random().nextInt(10000));
        order.setOrderNo(orderNo);
        order.setStatus(STATUS_CREATED);
        order.setCreatedAt(LocalDateTime.now());
        order.setUpdatedAt(LocalDateTime.now());
        order.setDeleted(0);
        stocktakeOrderMapper.insert(order);

        // For each location, query current inventory and create stocktake items
        for (Long locationId : locationIds) {
            LambdaQueryWrapper<Inventory> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(Inventory::getWarehouseId, order.getWarehouseId())
                    .eq(Inventory::getLocationId, locationId);
            List<Inventory> inventories = inventoryMapper.selectList(wrapper);

            for (Inventory inv : inventories) {
                StocktakeOrderItem item = new StocktakeOrderItem();
                item.setOrderId(order.getId());
                item.setLocationId(locationId);
                item.setSkuId(inv.getSkuId());
                item.setBatchNo(inv.getBatchNo());
                item.setSystemQty(inv.getQtyOnHand());
                item.setStatus(STATUS_CREATED);
                item.setCreatedAt(LocalDateTime.now());
                item.setUpdatedAt(LocalDateTime.now());
                stocktakeOrderItemMapper.insert(item);
            }
        }

        return order;
    }

    @Override
    @Transactional
    public void countItems(Long orderId, List<CountItemDTO> counts) {
        StocktakeOrder order = stocktakeOrderMapper.selectById(orderId);
        if (order == null) {
            throw new BusinessException(404, "Stocktake order not found");
        }

        for (CountItemDTO count : counts) {
            StocktakeOrderItem item = stocktakeOrderItemMapper.selectById(count.getItemId());
            if (item == null || !item.getOrderId().equals(orderId)) {
                throw new BusinessException(400, "Invalid stocktake item: " + count.getItemId());
            }
            item.setActualQty(count.getActualQty());
            item.setDiffQty(count.getActualQty().subtract(item.getSystemQty()));
            item.setStatus(STATUS_COUNTED);
            item.setUpdatedAt(LocalDateTime.now());
            stocktakeOrderItemMapper.updateById(item);
        }

        // Check if all items are counted
        LambdaQueryWrapper<StocktakeOrderItem> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(StocktakeOrderItem::getOrderId, orderId)
                .ne(StocktakeOrderItem::getStatus, STATUS_COUNTED);
        Long uncountedCount = stocktakeOrderItemMapper.selectCount(wrapper);

        if (uncountedCount == 0) {
            order.setStatus(STATUS_PENDING_REVIEW);
            order.setUpdatedAt(LocalDateTime.now());
            stocktakeOrderMapper.updateById(order);
        }
    }

    @Override
    @Transactional
    public void reviewOrder(Long orderId, Long reviewerId) {
        StocktakeOrder order = stocktakeOrderMapper.selectById(orderId);
        if (order == null) {
            throw new BusinessException(404, "Stocktake order not found");
        }
        if (!STATUS_PENDING_REVIEW.equals(order.getStatus())) {
            throw new BusinessException(400, "Order status must be PENDING_REVIEW to review");
        }

        order.setStatus(STATUS_REVIEWED);
        order.setUpdatedAt(LocalDateTime.now());
        stocktakeOrderMapper.updateById(order);
    }

    @Override
    @Transactional
    public void adjustInventory(Long orderId, Long operatorId) {
        StocktakeOrder order = stocktakeOrderMapper.selectById(orderId);
        if (order == null) {
            throw new BusinessException(404, "Stocktake order not found");
        }
        if (!STATUS_REVIEWED.equals(order.getStatus())) {
            throw new BusinessException(400, "Order status must be REVIEWED to adjust inventory");
        }

        // Get all items with diffQty != 0
        LambdaQueryWrapper<StocktakeOrderItem> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(StocktakeOrderItem::getOrderId, orderId);
        List<StocktakeOrderItem> items = stocktakeOrderItemMapper.selectList(wrapper);

        for (StocktakeOrderItem item : items) {
            if (item.getDiffQty() != null && item.getDiffQty().compareTo(BigDecimal.ZERO) != 0) {
                // Find the inventory record for this item
                LambdaQueryWrapper<Inventory> invWrapper = new LambdaQueryWrapper<>();
                invWrapper.eq(Inventory::getWarehouseId, order.getWarehouseId())
                        .eq(Inventory::getLocationId, item.getLocationId())
                        .eq(Inventory::getSkuId, item.getSkuId());
                if (item.getBatchNo() != null) {
                    invWrapper.eq(Inventory::getBatchNo, item.getBatchNo());
                } else {
                    invWrapper.isNull(Inventory::getBatchNo);
                }
                Inventory inventory = inventoryMapper.selectOne(invWrapper);

                if (inventory != null) {
                    inventoryService.adjustStock(inventory.getId(), item.getDiffQty(), order.getOrderNo(), operatorId);
                }
            }
        }

        order.setStatus(STATUS_COMPLETED);
        order.setUpdatedAt(LocalDateTime.now());
        stocktakeOrderMapper.updateById(order);
    }

    @Override
    public StocktakeOrder getOrderDetail(Long orderId) {
        StocktakeOrder order = stocktakeOrderMapper.selectById(orderId);
        if (order == null) {
            throw new BusinessException(404, "Stocktake order not found");
        }
        return order;
    }
}
