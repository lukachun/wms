package com.wms.inventory.domain.model;

import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;

class QuantityTest {

    @Test
    void of_positive_value_creates_quantity() {
        Quantity qty = Quantity.of(10);
        assertEquals(new BigDecimal("10"), qty.value());
    }

    @Test
    void of_zero_creates_quantity() {
        Quantity qty = Quantity.ZERO;
        assertEquals(BigDecimal.ZERO, qty.value());
    }

    @Test
    void of_negative_throws_exception() {
        assertThrows(IllegalArgumentException.class, () -> Quantity.of(-1));
    }

    @Test
    void of_null_throws_exception() {
        assertThrows(NullPointerException.class, () -> Quantity.of((BigDecimal) null));
    }

    @Test
    void add_returns_sum() {
        Quantity a = Quantity.of(10);
        Quantity b = Quantity.of(5);
        assertEquals(Quantity.of(15), a.add(b));
    }

    @Test
    void subtract_returns_difference() {
        Quantity a = Quantity.of(10);
        Quantity b = Quantity.of(3);
        assertEquals(Quantity.of(7), a.subtract(b));
    }

    @Test
    void subtract_below_zero_throws_exception() {
        Quantity a = Quantity.of(3);
        Quantity b = Quantity.of(5);
        assertThrows(IllegalArgumentException.class, () -> a.subtract(b));
    }

    @Test
    void lessThan_returns_true_when_smaller() {
        assertTrue(Quantity.of(3).lessThan(Quantity.of(5)));
        assertFalse(Quantity.of(5).lessThan(Quantity.of(3)));
        assertFalse(Quantity.of(5).lessThan(Quantity.of(5)));
    }

    @Test
    void negate_returns_negative_big_decimal() {
        Quantity qty = Quantity.of(10);
        assertEquals(new BigDecimal("-10"), qty.negate());
    }
}
