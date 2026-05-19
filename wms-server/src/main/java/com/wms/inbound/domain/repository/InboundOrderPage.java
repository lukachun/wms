package com.wms.inbound.domain.repository;

import com.wms.inbound.domain.model.InboundOrder;
import java.util.List;

public record InboundOrderPage(List<InboundOrder> records, long total) {}
