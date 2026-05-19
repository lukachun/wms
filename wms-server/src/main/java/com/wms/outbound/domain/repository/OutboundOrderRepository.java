package com.wms.outbound.domain.repository;

import com.wms.outbound.domain.model.OutboundOrder;
import java.util.Optional;

public interface OutboundOrderRepository {
    Optional<OutboundOrder> findById(Long id);
    OutboundOrder save(OutboundOrder order);
    OutboundOrderPage findByCondition(String orderNo, String status, Long warehouseId, int page, int size);
}
