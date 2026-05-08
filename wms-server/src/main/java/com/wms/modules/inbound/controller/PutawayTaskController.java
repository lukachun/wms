package com.wms.modules.inbound.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.wms.common.result.R;
import com.wms.modules.inbound.model.entity.PutawayTask;
import com.wms.modules.inbound.service.PutawayTaskService;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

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

    @PostMapping("/{id}/confirm")
    public R<Void> confirm(@PathVariable Long id, @RequestBody ConfirmRequest request) {
        putawayTaskService.confirmPutaway(id, request.getToLocationId(), request.getOperatorId());
        return R.success(null);
    }

    @Data
    public static class ConfirmRequest {
        private Long toLocationId;
        private Long operatorId;
    }
}
