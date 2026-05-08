package com.wms.modules.stocktake.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.wms.common.result.R;
import com.wms.modules.stocktake.mapper.StocktakeOrderItemMapper;
import com.wms.modules.stocktake.mapper.StocktakeOrderMapper;
import com.wms.modules.stocktake.model.dto.CountRequest;
import com.wms.modules.stocktake.model.dto.CreateStocktakeRequest;
import com.wms.modules.stocktake.model.dto.StocktakeOrderDetailVO;
import com.wms.modules.stocktake.model.entity.StocktakeOrder;
import com.wms.modules.stocktake.model.entity.StocktakeOrderItem;
import com.wms.modules.stocktake.service.StocktakeOrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/stocktakes")
@RequiredArgsConstructor
public class StocktakeOrderController {

    private final StocktakeOrderService stocktakeOrderService;
    private final StocktakeOrderMapper stocktakeOrderMapper;
    private final StocktakeOrderItemMapper stocktakeOrderItemMapper;

    @GetMapping
    public R<Page<StocktakeOrder>> list(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) String orderNo,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Long warehouseId) {
        Page<StocktakeOrder> pageParam = new Page<>(page, size);
        LambdaQueryWrapper<StocktakeOrder> wrapper = new LambdaQueryWrapper<>();
        wrapper.like(StringUtils.hasText(orderNo), StocktakeOrder::getOrderNo, orderNo)
                .eq(StringUtils.hasText(status), StocktakeOrder::getStatus, status)
                .eq(warehouseId != null, StocktakeOrder::getWarehouseId, warehouseId)
                .orderByDesc(StocktakeOrder::getCreatedAt);
        Page<StocktakeOrder> result = stocktakeOrderMapper.selectPage(pageParam, wrapper);
        return R.success(result);
    }

    @GetMapping("/{id}")
    public R<StocktakeOrderDetailVO> getById(@PathVariable Long id) {
        StocktakeOrder order = stocktakeOrderService.getOrderDetail(id);
        LambdaQueryWrapper<StocktakeOrderItem> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(StocktakeOrderItem::getOrderId, id);
        List<StocktakeOrderItem> items = stocktakeOrderItemMapper.selectList(wrapper);

        StocktakeOrderDetailVO vo = new StocktakeOrderDetailVO();
        vo.setOrder(order);
        vo.setItems(items);
        return R.success(vo);
    }

    @PostMapping
    public R<StocktakeOrder> create(@RequestBody CreateStocktakeRequest request) {
        StocktakeOrder order = new StocktakeOrder();
        order.setWarehouseId(request.getWarehouseId());
        order.setStocktakeType(request.getStocktakeType());
        order.setStocktakeMethod(request.getStocktakeMethod());
        order.setRemark(request.getRemark());
        StocktakeOrder created = stocktakeOrderService.createOrder(order, request.getLocationIds());
        return R.success(created);
    }

    @PostMapping("/{id}/count")
    public R<Void> count(@PathVariable Long id, @RequestBody CountRequest request) {
        stocktakeOrderService.countItems(id, request.getItems());
        return R.success(null);
    }

    @PostMapping("/{id}/review")
    public R<Void> review(@PathVariable Long id) {
        // In a real scenario, reviewerId would come from the authenticated user context
        stocktakeOrderService.reviewOrder(id, null);
        return R.success(null);
    }

    @PostMapping("/{id}/adjust")
    public R<Void> adjust(@PathVariable Long id) {
        // In a real scenario, operatorId would come from the authenticated user context
        stocktakeOrderService.adjustInventory(id, null);
        return R.success(null);
    }
}
