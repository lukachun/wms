package com.wms.inventory.domain.repository;

public record TransactionQueryCondition(
    Long skuId,
    String bizType
) {}
