package com.wms.inbound.interfaces.rest;

import com.wms.inbound.application.InboundApplicationService;
import com.wms.inbound.application.dto.CreatePutawayTaskCommand;
import com.wms.shared.result.R;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.Map;

@RestController
@RequestMapping("/api/putaway-tasks")
public class PutawayTaskController {

    private final InboundApplicationService appService;

    public PutawayTaskController(InboundApplicationService appService) {
        this.appService = appService;
    }

    @GetMapping
    public R<Map<String, Object>> list(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) String status) {
        Map<String, Object> result = appService.listPutawayTasks(status, page, size);
        return R.success(result);
    }

    @PostMapping
    public R<Void> create(@RequestBody CreateRequest request) {
        CreatePutawayTaskCommand cmd = new CreatePutawayTaskCommand(
            request.orderId, request.skuId, request.qty,
            request.fromLocationId, request.toLocationId, request.batchNo);
        appService.createPutawayTask(cmd);
        return R.success(null);
    }

    @PostMapping("/{id}/confirm")
    public R<Void> confirm(@PathVariable Long id, @RequestBody ConfirmRequest request) {
        appService.confirmPutaway(id, request.toLocationId, request.operatorId);
        return R.success(null);
    }

    // ======== Request DTOs ========

    public static class CreateRequest {
        public Long orderId;
        public Long skuId;
        public BigDecimal qty;
        public Long fromLocationId;
        public Long toLocationId;
        public String batchNo;
    }

    public static class ConfirmRequest {
        public Long toLocationId;
        public Long operatorId;
    }
}
