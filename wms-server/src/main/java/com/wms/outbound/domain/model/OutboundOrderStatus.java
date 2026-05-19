package com.wms.outbound.domain.model;

public enum OutboundOrderStatus {
    NEW, ALLOCATED, PICKED, SHIPPED, CANCELLED;

    public boolean canAllocate() { return this == NEW; }
    public boolean canShip() { return this == PICKED; }
    public boolean canCancel() { return this == NEW || this == ALLOCATED; }
}
