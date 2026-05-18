package com.wms.modules.inbound.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.wms.shared.result.R;
import com.wms.modules.inbound.model.entity.InboundOrder;
import com.wms.modules.inbound.model.entity.InboundOrderItem;
import com.wms.modules.inbound.model.vo.InboundOrderDetailVO;
import com.wms.modules.inbound.service.InboundOrderService;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/inbound-orders")
@RequiredArgsConstructor
public class InboundOrderController {

    private final InboundOrderService inboundOrderService;

    @GetMapping
    public R<Page<InboundOrder>> list(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) String orderNo,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Long warehouseId) {
        Page<InboundOrder> pageParam = new Page<>(page, size);
        Page<InboundOrder> result = inboundOrderService.listOrders(pageParam, orderNo, status, warehouseId);
        return R.success(result);
    }

    @GetMapping("/{id}")
    public R<InboundOrderDetailVO> getById(@PathVariable Long id) {
        InboundOrderDetailVO detail = inboundOrderService.getOrderDetail(id);
        return R.success(detail);
    }

    @PostMapping
    public R<Void> create(@RequestBody CreateOrderRequest request) {
        InboundOrder order = new InboundOrder();
        order.setBizType(request.getBizType());
        order.setWarehouseId(request.getWarehouseId());
        order.setOwnerId(request.getOwnerId());
        order.setSupplierId(request.getSupplierId());
        order.setExpectedArrivalDate(request.getExpectedArrivalDate());
        order.setRemark(request.getRemark());

        inboundOrderService.createOrder(order, request.getItems());
        return R.success(null);
    }

    @PostMapping("/{id}/receive")
    public R<Void> receive(@PathVariable Long id, @RequestBody ReceiveRequest request) {
        inboundOrderService.receive(
                id,
                request.getItemId(),
                request.getQty(),
                request.getBatchNo(),
                request.getProductionDate(),
                request.getExpiryDate(),
                request.getOperatorId()
        );
        return R.success(null);
    }

    @PostMapping("/{id}/cancel")
    public R<Void> cancel(@PathVariable Long id) {
        inboundOrderService.cancelOrder(id);
        return R.success(null);
    }

    @Data
    public static class CreateOrderRequest {
        private String bizType;
        private Long warehouseId;
        private Long ownerId;
        private Long supplierId;
        private LocalDate expectedArrivalDate;
        private String remark;
        private List<InboundOrderItem> items;
    }

    @Data
    public static class ReceiveRequest {
        private Long itemId;
        private BigDecimal qty;
        private String batchNo;
        private LocalDate productionDate;
        private LocalDate expiryDate;
        private Long operatorId;
    }
}
