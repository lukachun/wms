package com.wms.modules.outbound.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.wms.shared.result.R;
import com.wms.modules.outbound.mapper.OutboundOrderMapper;
import com.wms.modules.outbound.model.entity.OutboundOrder;
import com.wms.modules.outbound.model.entity.OutboundOrderItem;
import com.wms.modules.outbound.service.OutboundOrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/outbound-orders")
@RequiredArgsConstructor
public class OutboundOrderController {

    private final OutboundOrderService outboundOrderService;
    private final OutboundOrderMapper outboundOrderMapper;

    @GetMapping
    public R<Page<OutboundOrder>> list(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) String orderNo,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Long warehouseId) {
        Page<OutboundOrder> pageParam = new Page<>(page, size);
        LambdaQueryWrapper<OutboundOrder> query = new LambdaQueryWrapper<OutboundOrder>()
                .like(StringUtils.hasText(orderNo), OutboundOrder::getOrderNo, orderNo)
                .eq(StringUtils.hasText(status), OutboundOrder::getStatus, status)
                .eq(warehouseId != null, OutboundOrder::getWarehouseId, warehouseId)
                .orderByDesc(OutboundOrder::getCreatedAt);
        Page<OutboundOrder> result = outboundOrderMapper.selectPage(pageParam, query);
        return R.success(result);
    }

    @GetMapping("/{id}")
    public R<Map<String, Object>> getById(@PathVariable Long id) {
        Map<String, Object> detail = outboundOrderService.getOrderDetail(id);
        return R.success(detail);
    }

    @PostMapping
    public R<Void> create(@RequestBody CreateOutboundOrderRequest request) {
        OutboundOrder order = new OutboundOrder();
        order.setBizType(request.getBizType());
        order.setWarehouseId(request.getWarehouseId());
        order.setOwnerId(request.getOwnerId());
        order.setCustomerId(request.getCustomerId());
        order.setRemark(request.getRemark());

        outboundOrderService.createOrder(order, request.getItems());
        return R.success(null);
    }

    @PostMapping("/{id}/allocate")
    public R<Void> allocate(@PathVariable Long id) {
        outboundOrderService.allocateInventory(id);
        return R.success(null);
    }

    @PostMapping("/{id}/ship")
    public R<Void> ship(@PathVariable Long id) {
        outboundOrderService.shipOrder(id);
        return R.success(null);
    }

    @PostMapping("/{id}/cancel")
    public R<Void> cancel(@PathVariable Long id) {
        outboundOrderService.cancelOrder(id);
        return R.success(null);
    }

    @lombok.Data
    public static class CreateOutboundOrderRequest {
        private String bizType;
        private Long warehouseId;
        private Long ownerId;
        private Long customerId;
        private String remark;
        private List<OutboundOrderItem> items;
    }
}
