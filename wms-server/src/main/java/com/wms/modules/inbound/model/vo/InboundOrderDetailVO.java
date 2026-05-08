package com.wms.modules.inbound.model.vo;

import com.wms.modules.inbound.model.entity.InboundOrder;
import com.wms.modules.inbound.model.entity.InboundOrderItem;
import lombok.Data;

import java.util.List;

@Data
public class InboundOrderDetailVO {
    private InboundOrder order;
    private List<InboundOrderItem> items;
}
