package com.wms.stocktake.domain.model;

import java.math.BigDecimal;

public record CountEntry(Long itemId, BigDecimal actualQty) {}
