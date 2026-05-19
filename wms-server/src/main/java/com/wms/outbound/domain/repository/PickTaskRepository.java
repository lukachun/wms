package com.wms.outbound.domain.repository;

import com.wms.outbound.domain.model.PickTask;
import java.util.List;
import java.util.Optional;

public interface PickTaskRepository {
    Optional<PickTask> findById(Long id);
    PickTask save(PickTask task);
    List<PickTask> findByOrderId(Long orderId);
    List<PickTask> findByOrderIdAndStatus(Long orderId, String status);
    long countByOrderIdAndStatusNot(Long orderId, String status);
    PickTaskPage findByCondition(String status, Long orderId, int page, int size);
}
