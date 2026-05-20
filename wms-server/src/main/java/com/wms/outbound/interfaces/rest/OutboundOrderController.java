package com.wms.outbound.interfaces.rest;

import com.wms.outbound.application.OutboundApplicationService;
import com.wms.outbound.application.dto.CreateOutboundOrderCommand;
import com.wms.outbound.application.dto.OutboundItemLine;
import com.wms.shared.result.R;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/outbound-orders")
public class OutboundOrderController {

    private final OutboundApplicationService outboundAppService;

    public OutboundOrderController(OutboundApplicationService outboundAppService) {
        this.outboundAppService = outboundAppService;
    }

    @GetMapping
    public R<Map<String, Object>> list(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) String orderNo,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Long warehouseId) {
        Map<String, Object> result = outboundAppService.listOrders(orderNo, status, warehouseId, page, size);
        return R.success(result);
    }

    @GetMapping("/{id}")
    public R<Map<String, Object>> getById(@PathVariable Long id) {
        Map<String, Object> detail = outboundAppService.getOrderDetail(id);
        return R.success(detail);
    }

    @PostMapping
    public R<Void> create(@RequestBody CreateOrderRequest request) {
        List<OutboundItemLine> items = request.getItems().stream()
            .map(i -> new OutboundItemLine(i.getSkuId(), i.getRequiredQty(), i.getBatchNo()))
            .toList();

        CreateOutboundOrderCommand cmd = new CreateOutboundOrderCommand(
            request.getBizType(), request.getWarehouseId(), request.getOwnerId(),
            request.getCustomerId(), request.getRemark(), items);

        outboundAppService.createOrder(cmd);
        return R.success(null);
    }

    @PostMapping("/{id}/allocate")
    public R<Void> allocate(@PathVariable Long id) {
        outboundAppService.allocateInventory(id);
        return R.success(null);
    }

    @PostMapping("/{id}/ship")
    public R<Void> ship(@PathVariable Long id) {
        outboundAppService.shipOrder(id);
        return R.success(null);
    }

    @PostMapping("/{id}/cancel")
    public R<Void> cancel(@PathVariable Long id) {
        outboundAppService.cancelOrder(id);
        return R.success(null);
    }

    // ======== Request DTOs ========

    @lombok.Data
    public static class CreateOrderRequest {
        private String bizType;
        private Long warehouseId;
        private Long ownerId;
        private Long customerId;
        private String remark;
        private List<ItemRequest> items;
    }

    @lombok.Data
    public static class ItemRequest {
        private Long skuId;
        private BigDecimal requiredQty;
        private String batchNo;
    }
}
