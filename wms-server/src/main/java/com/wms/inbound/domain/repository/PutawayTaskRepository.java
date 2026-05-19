package com.wms.inbound.domain.repository;

import com.wms.inbound.domain.model.PutawayTask;
import java.util.Optional;

public interface PutawayTaskRepository {
    Optional<PutawayTask> findById(Long id);
    PutawayTask save(PutawayTask task);
    PutawayTaskPage findByCondition(String status, int page, int size);
}
