package com.wms.outbound.domain.repository;

import com.wms.outbound.domain.model.OutboundOrder;
import java.util.List;

public record OutboundOrderPage(List<OutboundOrder> records, long total) {}
