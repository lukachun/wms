package com.wms.stocktake.infrastructure.persistence;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.wms.stocktake.domain.model.StocktakeOrder;
import com.wms.stocktake.domain.model.StocktakeOrderItem;
import com.wms.stocktake.domain.model.StocktakeStatus;
import com.wms.stocktake.domain.repository.StocktakeOrderPage;
import com.wms.stocktake.domain.repository.StocktakeOrderRepository;
import com.wms.stocktake.infrastructure.persistence.mapper.StocktakeOrderItemMapper;
import com.wms.stocktake.infrastructure.persistence.mapper.StocktakeOrderMapper;
import com.wms.stocktake.infrastructure.persistence.po.StocktakeOrderItemPO;
import com.wms.stocktake.infrastructure.persistence.po.StocktakeOrderPO;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public class StocktakeOrderRepositoryImpl implements StocktakeOrderRepository {

    private final StocktakeOrderMapper orderMapper;
    private final StocktakeOrderItemMapper itemMapper;

    public StocktakeOrderRepositoryImpl(StocktakeOrderMapper orderMapper,
                                         StocktakeOrderItemMapper itemMapper) {
        this.orderMapper = orderMapper;
        this.itemMapper = itemMapper;
    }

    @Override
    public Optional<StocktakeOrder> findById(Long id) {
        StocktakeOrderPO po = orderMapper.selectById(id);
        if (po == null) {
            return Optional.empty();
        }
        List<StocktakeOrderItemPO> itemPOs = itemMapper.selectList(
            new LambdaQueryWrapper<StocktakeOrderItemPO>()
                .eq(StocktakeOrderItemPO::getOrderId, id));
        return Optional.of(toDomain(po, itemPOs));
    }

    @Override
    public StocktakeOrder save(StocktakeOrder order) {
        StocktakeOrderPO po = toOrderPO(order);
        if (po.getId() == null) {
            po.setCreatedAt(LocalDateTime.now());
            po.setUpdatedAt(LocalDateTime.now());
            orderMapper.insert(po);
            order.setId(po.getId());

            // Save items
            for (StocktakeOrderItem item : order.getItems()) {
                StocktakeOrderItemPO itemPO = toItemPO(item);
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

            // Upsert items
            for (StocktakeOrderItem item : order.getItems()) {
                if (item.getId() != null) {
                    StocktakeOrderItemPO itemPO = toItemPO(item);
                    itemPO.setUpdatedAt(LocalDateTime.now());
                    itemMapper.updateById(itemPO);
                } else {
                    StocktakeOrderItemPO itemPO = toItemPO(item);
                    itemPO.setOrderId(po.getId());
                    itemPO.setCreatedAt(LocalDateTime.now());
                    itemPO.setUpdatedAt(LocalDateTime.now());
                    itemMapper.insert(itemPO);
                    item.setId(itemPO.getId());
                    item.setOrderId(po.getId());
                }
            }
        }
        return order;
    }

    @Override
    public StocktakeOrderPage findByCondition(String orderNo, String status, Long warehouseId, int page, int size) {
        Page<StocktakeOrderPO> pageParam = new Page<>(page, size);
        LambdaQueryWrapper<StocktakeOrderPO> wrapper = new LambdaQueryWrapper<>();

        if (StringUtils.hasText(orderNo)) {
            wrapper.like(StocktakeOrderPO::getOrderNo, orderNo);
        }
        if (StringUtils.hasText(status)) {
            wrapper.eq(StocktakeOrderPO::getStatus, status);
        }
        if (warehouseId != null) {
            wrapper.eq(StocktakeOrderPO::getWarehouseId, warehouseId);
        }
        wrapper.orderByDesc(StocktakeOrderPO::getCreatedAt);

        Page<StocktakeOrderPO> result = orderMapper.selectPage(pageParam, wrapper);
        List<StocktakeOrder> records = result.getRecords().stream()
            .map(po -> toDomain(po, List.of()))
            .toList();
        return new StocktakeOrderPage(records, result.getTotal());
    }

    // ======== Mapping ========

    private StocktakeOrder toDomain(StocktakeOrderPO po, List<StocktakeOrderItemPO> itemPOs) {
        List<StocktakeOrderItem> items = itemPOs.stream().map(this::toItemDomain).toList();
        return StocktakeOrder.reconstitute(
            po.getId(), po.getOrderNo(), po.getWarehouseId(),
            po.getStocktakeType(), po.getStocktakeMethod(),
            StocktakeStatus.valueOf(po.getStatus()), po.getRemark(), po.getCreatedBy(),
            po.getCreatedAt(), po.getUpdatedAt(), po.getDeleted(), items);
    }

    private StocktakeOrderItem toItemDomain(StocktakeOrderItemPO po) {
        return StocktakeOrderItem.reconstitute(
            po.getId(), po.getOrderId(), po.getLocationId(), po.getSkuId(),
            po.getBatchNo(), po.getSystemQty(), po.getActualQty(),
            po.getDiffQty(), po.getDiffReason(), po.getStatus(),
            po.getCreatedAt(), po.getUpdatedAt());
    }

    private StocktakeOrderPO toOrderPO(StocktakeOrder order) {
        StocktakeOrderPO po = new StocktakeOrderPO();
        po.setId(order.getId());
        po.setOrderNo(order.getOrderNo());
        po.setWarehouseId(order.getWarehouseId());
        po.setStocktakeType(order.getStocktakeType());
        po.setStocktakeMethod(order.getStocktakeMethod());
        po.setStatus(order.getStatus().name());
        po.setRemark(order.getRemark());
        po.setCreatedBy(order.getCreatedBy());
        po.setDeleted(order.getDeleted());
        po.setCreatedAt(order.getCreatedAt());
        po.setUpdatedAt(order.getUpdatedAt());
        return po;
    }

    private StocktakeOrderItemPO toItemPO(StocktakeOrderItem item) {
        StocktakeOrderItemPO po = new StocktakeOrderItemPO();
        po.setId(item.getId());
        po.setOrderId(item.getOrderId());
        po.setLocationId(item.getLocationId());
        po.setSkuId(item.getSkuId());
        po.setBatchNo(item.getBatchNo());
        po.setSystemQty(item.getSystemQty());
        po.setActualQty(item.getActualQty());
        po.setDiffQty(item.getDiffQty());
        po.setDiffReason(item.getDiffReason());
        po.setStatus(item.getStatus());
        po.setCreatedAt(item.getCreatedAt());
        po.setUpdatedAt(item.getUpdatedAt());
        return po;
    }
}
