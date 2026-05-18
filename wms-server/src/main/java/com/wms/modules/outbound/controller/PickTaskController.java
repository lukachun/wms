package com.wms.modules.outbound.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.wms.shared.result.R;
import com.wms.modules.outbound.mapper.PickTaskMapper;
import com.wms.modules.outbound.model.entity.PickTask;
import com.wms.modules.outbound.service.OutboundOrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;

@RestController
@RequestMapping("/api/pick-tasks")
@RequiredArgsConstructor
public class PickTaskController {

    private final OutboundOrderService outboundOrderService;
    private final PickTaskMapper pickTaskMapper;

    @GetMapping
    public R<Page<PickTask>> list(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Long orderId) {
        Page<PickTask> pageParam = new Page<>(page, size);
        LambdaQueryWrapper<PickTask> query = new LambdaQueryWrapper<PickTask>()
                .eq(StringUtils.hasText(status), PickTask::getStatus, status)
                .eq(orderId != null, PickTask::getOrderId, orderId)
                .orderByDesc(PickTask::getCreatedAt);
        Page<PickTask> result = pickTaskMapper.selectPage(pageParam, query);
        return R.success(result);
    }

    @PostMapping("/{id}/confirm")
    public R<Void> confirm(@PathVariable Long id, @RequestBody ConfirmPickRequest request) {
        // operatorId would typically come from SecurityContext; using null here as placeholder
        outboundOrderService.confirmPick(id, request.getPickedQty(), request.getOperatorId());
        return R.success(null);
    }

    @lombok.Data
    public static class ConfirmPickRequest {
        private BigDecimal pickedQty;
        private Long operatorId;
    }
}
