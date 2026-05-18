package com.wms.inventory.domain.repository;

import com.wms.inventory.domain.model.Inventory;
import java.util.List;

public record InventoryPage(List<Inventory> records, long total) {}
