package com.wms.inventory.domain.model;

public class Inventory {

    private Long id;
    private Long warehouseId;
    private Long ownerId;
    private Long skuId;
    private Long locationId;
    private String batchNo;
    private StockStatus stockStatus;
    private Quantity qtyOnHand;
    private Quantity qtyAvailable;
    private Quantity qtyLocked;
    private Quantity qtyFrozen;
    private Integer version;

    private Inventory() {}

    public static Inventory create(Long warehouseId, Long ownerId, Long skuId,
                                   Long locationId, String batchNo, StockStatus stockStatus) {
        Inventory inv = new Inventory();
        inv.warehouseId = warehouseId;
        inv.ownerId = ownerId;
        inv.skuId = skuId;
        inv.locationId = locationId;
        inv.batchNo = batchNo;
        inv.stockStatus = stockStatus;
        inv.qtyOnHand = Quantity.ZERO;
        inv.qtyAvailable = Quantity.ZERO;
        inv.qtyLocked = Quantity.ZERO;
        inv.qtyFrozen = Quantity.ZERO;
        inv.version = 0;
        return inv;
    }

    public void addStock(Quantity qty) {
        this.qtyOnHand = this.qtyOnHand.add(qty);
        this.qtyAvailable = this.qtyAvailable.add(qty);
    }

    public InventoryLock lock(Quantity qty, String bizType, String bizNo) {
        if (this.qtyAvailable.lessThan(qty)) {
            throw new IllegalArgumentException(
                "Insufficient available stock: need " + qty.value() + ", have " + qtyAvailable.value());
        }
        this.qtyAvailable = this.qtyAvailable.subtract(qty);
        this.qtyLocked = this.qtyLocked.add(qty);
        return InventoryLock.create(this.id, qty, bizType, bizNo);
    }

    public void deductLocked(Quantity qty) {
        this.qtyOnHand = this.qtyOnHand.subtract(qty);
        this.qtyLocked = this.qtyLocked.subtract(qty);
    }

    public void releaseLock(Quantity qty) {
        this.qtyLocked = this.qtyLocked.subtract(qty);
        this.qtyAvailable = this.qtyAvailable.add(qty);
    }

    public void freeze(Quantity qty) {
        if (this.qtyAvailable.lessThan(qty)) {
            throw new IllegalArgumentException(
                "Insufficient available stock to freeze: need " + qty.value() + ", have " + qtyAvailable.value());
        }
        this.qtyAvailable = this.qtyAvailable.subtract(qty);
        this.qtyFrozen = this.qtyFrozen.add(qty);
    }

    public void unfreeze(Quantity qty) {
        this.qtyFrozen = this.qtyFrozen.subtract(qty);
        this.qtyAvailable = this.qtyAvailable.add(qty);
    }

    public void adjust(Quantity positiveQty) {
        this.qtyOnHand = this.qtyOnHand.add(positiveQty);
        this.qtyAvailable = this.qtyAvailable.add(positiveQty);
    }

    public void adjustNegative(Quantity qty) {
        this.qtyOnHand = this.qtyOnHand.subtract(qty);
        this.qtyAvailable = this.qtyAvailable.subtract(qty);
    }

    // Getters (no setters — state changes only through business methods)
    public Long getId() { return id; }
    public Long getWarehouseId() { return warehouseId; }
    public Long getOwnerId() { return ownerId; }
    public Long getSkuId() { return skuId; }
    public Long getLocationId() { return locationId; }
    public String getBatchNo() { return batchNo; }
    public StockStatus getStockStatus() { return stockStatus; }
    public Quantity getQtyOnHand() { return qtyOnHand; }
    public Quantity getQtyAvailable() { return qtyAvailable; }
    public Quantity getQtyLocked() { return qtyLocked; }
    public Quantity getQtyFrozen() { return qtyFrozen; }
    public Integer getVersion() { return version; }

    // Public: used by repository for reconstitution from persistence
    public void setId(Long id) { this.id = id; }
    public void setVersion(Integer version) { this.version = version; }

    public static Inventory reconstitute(Long id, Long warehouseId, Long ownerId, Long skuId,
                                  Long locationId, String batchNo, StockStatus stockStatus,
                                  Quantity qtyOnHand, Quantity qtyAvailable,
                                  Quantity qtyLocked, Quantity qtyFrozen, Integer version) {
        Inventory inv = new Inventory();
        inv.id = id;
        inv.warehouseId = warehouseId;
        inv.ownerId = ownerId;
        inv.skuId = skuId;
        inv.locationId = locationId;
        inv.batchNo = batchNo;
        inv.stockStatus = stockStatus;
        inv.qtyOnHand = qtyOnHand;
        inv.qtyAvailable = qtyAvailable;
        inv.qtyLocked = qtyLocked;
        inv.qtyFrozen = qtyFrozen;
        inv.version = version;
        return inv;
    }
}
