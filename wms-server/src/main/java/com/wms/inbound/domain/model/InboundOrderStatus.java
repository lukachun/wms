package com.wms.inbound.domain.model;

public enum InboundOrderStatus {
    NEW, PARTIAL_RECEIVED, RECEIVED, COMPLETED, CANCELLED;

    public boolean canTransitionTo(InboundOrderStatus target) {
        return switch (this) {
            case NEW -> target == PARTIAL_RECEIVED || target == RECEIVED || target == CANCELLED;
            case PARTIAL_RECEIVED -> target == RECEIVED || target == CANCELLED;
            case RECEIVED -> target == COMPLETED;
            case COMPLETED, CANCELLED -> false;
        };
    }

    public void assertCanTransitionTo(InboundOrderStatus target) {
        if (!canTransitionTo(target)) {
            throw new IllegalStateException(
                String.format("Cannot transition from %s to %s", this, target));
        }
    }
}
