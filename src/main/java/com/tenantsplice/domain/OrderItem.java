package com.tenantsplice.domain;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.UUID;

public record OrderItem(
        OrderKey key,
        UUID itemId,
        int quantity,
        long unitPricePaise) {

    public OrderItem {

        Objects.requireNonNull(
                key, "Missing order key");

        Objects.requireNonNull(
                itemId, "Missing item ID");

        if (quantity <= 0) {

            throw new IllegalArgumentException(
                    "Invalid quantity");
        }

        if (unitPricePaise < 0) {

            throw new IllegalArgumentException(
                    "Negative price");
        }
    }

    public BigDecimal lineTotal() {

        BigDecimal price =
                BigDecimal.valueOf(unitPricePaise, 2);

        return price.multiply(
                BigDecimal.valueOf(quantity));
    }
}