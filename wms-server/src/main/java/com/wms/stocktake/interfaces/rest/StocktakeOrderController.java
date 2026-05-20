package com.wms.stocktake.interfaces.rest;

import com.wms.shared.result.R;
import com.wms.stocktake.application.StocktakeApplicationService;
import com.wms.stocktake.application.dto.CreateStocktakeCommand;
import com.wms.stocktake.domain.model.CountEntry;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/stocktakes")
public class StocktakeOrderController {

    private final StocktakeApplicationService appService;

    public StocktakeOrderController(StocktakeApplicationService appService) {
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
    public R<Map<String, Object>> create(@RequestBody CreateStocktakeRequest request) {
        CreateStocktakeCommand cmd = new CreateStocktakeCommand(
            request.warehouseId, request.stocktakeType,
            request.stocktakeMethod, request.remark, request.locationIds);
        Map<String, Object> created = appService.createOrder(cmd);
        return R.success(created);
    }

    @PostMapping("/{id}/count")
    public R<Void> count(@PathVariable Long id, @RequestBody CountRequest request) {
        List<CountEntry> counts = request.items.stream()
            .map(item -> new CountEntry(item.itemId, item.actualQty))
            .toList();
        appService.countItems(id, counts);
        return R.success(null);
    }

    @PostMapping("/{id}/review")
    public R<Void> review(@PathVariable Long id) {
        appService.reviewOrder(id);
        return R.success(null);
    }

    @PostMapping("/{id}/adjust")
    public R<Void> adjust(@PathVariable Long id) {
        appService.adjustInventory(id, null);
        return R.success(null);
    }

    // ======== Request DTOs ========

    public static class CreateStocktakeRequest {
        public Long warehouseId;
        public String stocktakeType;
        public String stocktakeMethod;
        public String remark;
        public List<Long> locationIds;
    }

    public static class CountRequest {
        public List<CountItemRequest> items;
    }

    public static class CountItemRequest {
        public Long itemId;
        public BigDecimal actualQty;
    }
}
