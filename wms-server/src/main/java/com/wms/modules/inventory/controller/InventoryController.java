package com.wms.modules.inventory.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.wms.shared.result.R;
import com.wms.modules.inventory.mapper.InventoryMapper;
import com.wms.modules.inventory.mapper.InventoryTransactionMapper;
import com.wms.modules.inventory.model.entity.Inventory;
import com.wms.modules.inventory.model.entity.InventoryTransaction;
import com.wms.modules.inventory.service.InventoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.Map;

@RestController
@RequestMapping("/api/inventory")
@RequiredArgsConstructor
public class InventoryController {

    private final InventoryService inventoryService;
    private final InventoryMapper inventoryMapper;
    private final InventoryTransactionMapper transactionMapper;

    @GetMapping
    public R<Page<Inventory>> list(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) Long warehouseId,
            @RequestParam(required = false) Long skuId,
            @RequestParam(required = false) Long locationId,
            @RequestParam(required = false) String batchNo,
            @RequestParam(required = false) String stockStatus) {

        Page<Inventory> pageParam = new Page<>(page, size);
        LambdaQueryWrapper<Inventory> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(warehouseId != null, Inventory::getWarehouseId, warehouseId)
                .eq(skuId != null, Inventory::getSkuId, skuId)
                .eq(locationId != null, Inventory::getLocationId, locationId)
                .eq(batchNo != null && !batchNo.isEmpty(), Inventory::getBatchNo, batchNo)
                .eq(stockStatus != null && !stockStatus.isEmpty(), Inventory::getStockStatus, stockStatus)
                .orderByDesc(Inventory::getUpdatedAt);

        Page<Inventory> result = inventoryMapper.selectPage(pageParam, wrapper);
        return R.success(result);
    }

    @GetMapping("/transactions")
    public R<Page<InventoryTransaction>> transactions(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) Long skuId,
            @RequestParam(required = false) String bizType) {

        Page<InventoryTransaction> pageParam = new Page<>(page, size);
        LambdaQueryWrapper<InventoryTransaction> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(skuId != null, InventoryTransaction::getSkuId, skuId)
                .eq(bizType != null, InventoryTransaction::getBizType, bizType)
                .orderByDesc(InventoryTransaction::getCreatedAt);

        Page<InventoryTransaction> result = transactionMapper.selectPage(pageParam, wrapper);
        return R.success(result);
    }

    @PostMapping("/freeze")
    public R<Void> freeze(@RequestBody Map<String, Object> body) {
        Long inventoryId = Long.valueOf(body.get("inventoryId").toString());
        BigDecimal qty = new BigDecimal(body.get("qty").toString());
        String remark = body.get("remark") != null ? body.get("remark").toString() : null;
        inventoryService.freezeStock(inventoryId, qty, "FREEZE", remark);
        return R.success(null);
    }

    @PostMapping("/unfreeze")
    public R<Void> unfreeze(@RequestBody Map<String, Object> body) {
        Long inventoryId = Long.valueOf(body.get("inventoryId").toString());
        BigDecimal qty = new BigDecimal(body.get("qty").toString());
        String remark = body.get("remark") != null ? body.get("remark").toString() : null;
        inventoryService.unfreezeStock(inventoryId, qty, "UNFREEZE", remark);
        return R.success(null);
    }

    @PostMapping("/adjust")
    public R<Void> adjust(@RequestBody Map<String, Object> body) {
        Long inventoryId = Long.valueOf(body.get("inventoryId").toString());
        BigDecimal adjustQty = new BigDecimal(body.get("adjustQty").toString());
        String remark = body.get("remark") != null ? body.get("remark").toString() : null;
        inventoryService.adjustStock(inventoryId, adjustQty, remark, null);
        return R.success(null);
    }
}
