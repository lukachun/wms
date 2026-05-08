package com.wms.modules.outbound.service;

import com.wms.modules.outbound.model.entity.OutboundOrder;
import com.wms.modules.outbound.model.entity.OutboundOrderItem;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public interface OutboundOrderService {

    void createOrder(OutboundOrder order, List<OutboundOrderItem> items);

    void allocateInventory(Long orderId);

    void confirmPick(Long taskId, BigDecimal pickedQty, Long operatorId);

    void shipOrder(Long orderId);

    void cancelOrder(Long orderId);

    Map<String, Object> getOrderDetail(Long orderId);
}
