package com.wms.inventory.interfaces.rest;

import com.wms.inventory.application.InventoryApplicationService;
import com.wms.inventory.application.PageResult;
import com.wms.inventory.application.dto.*;
import com.wms.shared.result.R;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.Map;

@RestController
@RequestMapping("/api/inventory")
public class InventoryController {

    private final InventoryApplicationService appService;

    public InventoryController(InventoryApplicationService appService) {
        this.appService = appService;
    }

    @GetMapping
    public R<Map<String, Object>> list(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) Long warehouseId,
            @RequestParam(required = false) Long skuId,
            @RequestParam(required = false) Long locationId,
            @RequestParam(required = false) String batchNo,
            @RequestParam(required = false) String stockStatus) {
        PageResult<InventoryView> result = appService.listInventory(
            warehouseId, skuId, locationId, batchNo, stockStatus, page, size);
        return R.success(Map.of("records", result.records(), "total", result.total()));
    }

    @GetMapping("/transactions")
    public R<Map<String, Object>> transactions(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) Long skuId,
            @RequestParam(required = false) String bizType) {
        PageResult<InventoryTransactionView> result = appService.listTransactions(skuId, bizType, page, size);
        return R.success(Map.of("records", result.records(), "total", result.total()));
    }

    @PostMapping("/freeze")
    public R<Void> freeze(@Valid @RequestBody FreezeRequest request) {
        appService.freezeStock(new FreezeStockCommand(
            request.inventoryId, request.qty, "FREEZE", request.remark));
        return R.success(null);
    }

    @PostMapping("/unfreeze")
    public R<Void> unfreeze(@Valid @RequestBody UnfreezeRequest request) {
        appService.unfreezeStock(new UnfreezeStockCommand(
            request.inventoryId, request.qty, "UNFREEZE", request.remark));
        return R.success(null);
    }

    @PostMapping("/adjust")
    public R<Void> adjust(@Valid @RequestBody AdjustRequest request) {
        appService.adjustStock(new AdjustStockCommand(
            request.inventoryId, request.adjustQty, null, null));
        return R.success(null);
    }

    // Request DTOs as inner records
    public record FreezeRequest(@NotNull Long inventoryId, @NotNull @Positive BigDecimal qty, String remark) {}
    public record UnfreezeRequest(@NotNull Long inventoryId, @NotNull @Positive BigDecimal qty, String remark) {}
    public record AdjustRequest(@NotNull Long inventoryId, @NotNull BigDecimal adjustQty, String remark) {}
}
