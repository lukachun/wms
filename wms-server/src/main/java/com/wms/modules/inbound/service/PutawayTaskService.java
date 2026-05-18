package com.wms.modules.inbound.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.wms.modules.inbound.model.entity.PutawayTask;

public interface PutawayTaskService {

    Page<PutawayTask> listTasks(Page<PutawayTask> page, String status);

    void createTask(PutawayTask task);

    void confirmPutaway(Long taskId, Long toLocationId, Long operatorId);
}
