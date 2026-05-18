package com.wms.inventory.domain.repository;

import com.wms.inventory.domain.model.InventoryTransaction;
import java.util.List;

public record TransactionPage(List<InventoryTransaction> records, long total) {}
