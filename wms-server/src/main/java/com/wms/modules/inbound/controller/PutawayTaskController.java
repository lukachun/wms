package com.wms.modules.inbound.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.wms.shared.result.R;
import com.wms.modules.inbound.model.entity.PutawayTask;
import com.wms.modules.inbound.service.PutawayTaskService;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/putaway-tasks")
@RequiredArgsConstructor
public class PutawayTaskController {

    private final PutawayTaskService putawayTaskService;

    @GetMapping
    public R<Page<PutawayTask>> list(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) String status) {
        Page<PutawayTask> pageParam = new Page<>(page, size);
        Page<PutawayTask> result = putawayTaskService.listTasks(pageParam, status);
        return R.success(result);
    }

    @PostMapping
    public R<Void> create(@RequestBody CreateRequest request) {
        PutawayTask task = new PutawayTask();
        task.setOrderId(request.getOrderId());
        task.setSkuId(request.getSkuId());
        task.setQty(request.getQty());
        task.setFromLocationId(request.getFromLocationId());
        task.setToLocationId(request.getToLocationId());
        task.setBatchNo(request.getBatchNo());
        task.setStatus("PENDING");
        task.setCreatedAt(LocalDateTime.now());
        task.setUpdatedAt(LocalDateTime.now());
        putawayTaskService.createTask(task);
        return R.success(null);
    }

    @PostMapping("/{id}/confirm")
    public R<Void> confirm(@PathVariable Long id, @RequestBody ConfirmRequest request) {
        putawayTaskService.confirmPutaway(id, request.getToLocationId(), request.getOperatorId());
        return R.success(null);
    }

    @Data
    public static class CreateRequest {
        private Long orderId;
        private Long skuId;
        private BigDecimal qty;
        private Long fromLocationId;
        private Long toLocationId;
        private String batchNo;
    }

    @Data
    public static class ConfirmRequest {
        private Long toLocationId;
        private Long operatorId;
    }
}
