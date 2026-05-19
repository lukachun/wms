package com.wms.inbound.interfaces.rest;

import com.wms.inbound.application.InboundApplicationService;
import com.wms.inbound.application.dto.CreateOrderCommand;
import com.wms.inbound.application.dto.ItemLine;
import com.wms.inbound.application.dto.ReceiveCommand;
import com.wms.shared.result.R;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/inbound-orders")
public class InboundOrderController {

    private final InboundApplicationService appService;

    public InboundOrderController(InboundApplicationService appService) {
        this.appService = appService;
    }

    @GetMapping
    public R<Map<String, Object>> list(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) String orderNo,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Long warehouseId) {
        Map<String, Object> result = appService.listOrders(orderNo, status, warehouseId, page, size);
        return R.success(result);
    }

    @GetMapping("/{id}")
    public R<Map<String, Object>> getById(@PathVariable Long id) {
        Map<String, Object> detail = appService.getOrderDetail(id);
        return R.success(detail);
    }

    @PostMapping
    public R<Void> create(@RequestBody CreateOrderRequest request) {
        List<ItemLine> items = request.items != null
            ? request.items.stream()
                .map(i -> new ItemLine(i.skuId, i.expectedQty, i.batchNo, i.productionDate, i.expiryDate))
                .toList()
            : List.of();

        CreateOrderCommand cmd = new CreateOrderCommand(
            request.bizType, request.warehouseId, request.ownerId,
            request.supplierId, request.expectedArrivalDate, request.remark, items);

        appService.createOrder(cmd);
        return R.success(null);
    }

    @PostMapping("/{id}/receive")
    public R<Void> receive(@PathVariable Long id, @RequestBody ReceiveRequest request) {
        ReceiveCommand cmd = new ReceiveCommand(
            request.itemId, request.qty, request.batchNo,
            request.productionDate, request.expiryDate, request.operatorId);
        appService.receive(id, cmd);
        return R.success(null);
    }

    @PostMapping("/{id}/cancel")
    public R<Void> cancel(@PathVariable Long id) {
        appService.cancelOrder(id);
        return R.success(null);
    }

    // ======== Request DTOs ========

    public static class CreateOrderRequest {
        public String bizType;
        public Long warehouseId;
        public Long ownerId;
        public Long supplierId;
        public LocalDate expectedArrivalDate;
        public String remark;
        public List<ItemRequest> items;
    }

    public static class ItemRequest {
        public Long skuId;
        public BigDecimal expectedQty;
        public String batchNo;
        public LocalDate productionDate;
        public LocalDate expiryDate;
    }

    public static class ReceiveRequest {
        public Long itemId;
        public BigDecimal qty;
        public String batchNo;
        public LocalDate productionDate;
        public LocalDate expiryDate;
        public Long operatorId;
    }
}
