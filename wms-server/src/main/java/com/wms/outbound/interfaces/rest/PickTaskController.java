package com.wms.outbound.interfaces.rest;

import com.wms.outbound.application.OutboundApplicationService;
import com.wms.shared.result.R;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.Map;

@RestController
@RequestMapping("/api/pick-tasks")
public class PickTaskController {

    private final OutboundApplicationService outboundAppService;

    public PickTaskController(OutboundApplicationService outboundAppService) {
        this.outboundAppService = outboundAppService;
    }

    @GetMapping
    public R<Map<String, Object>> list(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Long orderId) {
        Map<String, Object> result = outboundAppService.listPickTasks(status, orderId, page, size);
        return R.success(result);
    }

    @PostMapping("/{id}/confirm")
    public R<Void> confirm(@PathVariable Long id, @RequestBody ConfirmPickRequest request) {
        outboundAppService.confirmPick(id, request.getPickedQty(), request.getOperatorId());
        return R.success(null);
    }

    @lombok.Data
    public static class ConfirmPickRequest {
        private BigDecimal pickedQty;
        private Long operatorId;
    }
}
