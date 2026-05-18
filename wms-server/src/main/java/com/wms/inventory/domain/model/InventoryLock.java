package com.wms.inventory.domain.model;

public class InventoryLock {

    private Long id;
    private Long inventoryId;
    private String bizType;
    private String bizNo;
    private Quantity lockedQty;
    private LockStatus status;

    private InventoryLock() {}

    public static InventoryLock create(Long inventoryId, Quantity qty, String bizType, String bizNo) {
        InventoryLock lock = new InventoryLock();
        lock.inventoryId = inventoryId;
        lock.bizType = bizType;
        lock.bizNo = bizNo;
        lock.lockedQty = qty;
        lock.status = LockStatus.LOCKED;
        return lock;
    }

    public void consume() { this.status = LockStatus.CONSUMED; }
    public void release() { this.status = LockStatus.RELEASED; }

    public Long getId() { return id; }
    public Long getInventoryId() { return inventoryId; }
    public String getBizType() { return bizType; }
    public String getBizNo() { return bizNo; }
    public Quantity getLockedQty() { return lockedQty; }
    public LockStatus getStatus() { return status; }

    public void setId(Long id) { this.id = id; }

    public static InventoryLock reconstitute(Long id, Long inventoryId, String bizType, String bizNo,
                                      Quantity lockedQty, LockStatus status) {
        InventoryLock lock = new InventoryLock();
        lock.id = id;
        lock.inventoryId = inventoryId;
        lock.bizType = bizType;
        lock.bizNo = bizNo;
        lock.lockedQty = lockedQty;
        lock.status = status;
        return lock;
    }
}
