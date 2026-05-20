package com.wms.stocktake.domain.model;

public enum StocktakeStatus {
    CREATED, PENDING_REVIEW, REVIEWED, COMPLETED;

    public boolean canCount() {
        return this == CREATED;
    }

    public boolean canReview() {
        return this == PENDING_REVIEW;
    }

    public boolean canAdjust() {
        return this == REVIEWED;
    }
}
