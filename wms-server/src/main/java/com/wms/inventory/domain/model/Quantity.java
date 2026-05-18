package com.wms.inventory.domain.model;

import java.math.BigDecimal;
import java.util.Objects;

public record Quantity(BigDecimal value) {

    public static final Quantity ZERO = new Quantity(BigDecimal.ZERO);

    public Quantity {
        Objects.requireNonNull(value, "Quantity value must not be null");
        if (value.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Quantity must be non-negative: " + value);
        }
    }

    public static Quantity of(int value) {
        return new Quantity(BigDecimal.valueOf(value));
    }

    public static Quantity of(BigDecimal value) {
        return new Quantity(value);
    }

    public boolean lessThan(Quantity other) {
        return this.value.compareTo(other.value) < 0;
    }

    public Quantity add(Quantity other) {
        return new Quantity(this.value.add(other.value));
    }

    public Quantity subtract(Quantity other) {
        BigDecimal result = this.value.subtract(other.value);
        if (result.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException(
                "Cannot subtract " + other.value + " from " + this.value + ": result would be negative");
        }
        return new Quantity(result);
    }

    public BigDecimal negate() {
        return this.value.negate();
    }
}
