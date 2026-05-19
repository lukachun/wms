package com.wms.inbound.domain.repository;

import com.wms.inbound.domain.model.InboundOrder;
import com.wms.inbound.domain.model.ReceiveRecord;

import java.util.Optional;

public interface InboundOrderRepository {
    Optional<InboundOrder> findById(Long id);
    InboundOrder save(InboundOrder order);
    void saveReceiveRecord(ReceiveRecord record);
    InboundOrderPage findByCondition(String orderNo, String status, Long warehouseId, int page, int size);
}
