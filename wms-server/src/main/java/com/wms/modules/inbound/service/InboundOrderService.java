package com.wms.modules.inbound.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.wms.modules.inbound.model.entity.InboundOrder;
import com.wms.modules.inbound.model.entity.InboundOrderItem;
import com.wms.modules.inbound.model.vo.InboundOrderDetailVO;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public interface InboundOrderService {

    void createOrder(InboundOrder order, List<InboundOrderItem> items);

    void receive(Long orderId, Long itemId, BigDecimal qty, String batchNo,
                 LocalDate productionDate, LocalDate expiryDate, Long operatorId);

    InboundOrderDetailVO getOrderDetail(Long orderId);

    void cancelOrder(Long orderId);

    Page<InboundOrder> listOrders(Page<InboundOrder> page, String orderNo, String status, Long warehouseId);
}
