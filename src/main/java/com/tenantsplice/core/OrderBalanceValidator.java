package com.tenantsplice.core;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import com.tenantsplice.domain.OrderItem;
import com.tenantsplice.domain.OrderKey;
import com.tenantsplice.domain.RecoveryModel.Order;

public final class OrderBalanceValidator {

    private OrderBalanceValidator() {
    }

    public static BigDecimal validate(
            Order order,
            List<OrderItem> items) {

        // Check empty item list

        if (items.isEmpty()) {

            throw new IllegalArgumentException(
                    "No items");
        }

        // Create expected tenant and order key

        OrderKey expectedKey = new OrderKey(
                order.tenantId(),
                order.orderId());

        // Track duplicate items

        Set<UUID> seen = new HashSet<>();

        // Initialize total

        BigDecimal total = BigDecimal.ZERO;

        for (OrderItem item : items) {

            // Validate tenant and order

            if (!expectedKey.equals(item.key())) {

                throw new IllegalArgumentException(
                        "Wrong tenant or order");
            }

            // Check duplicate item IDs

            if (!seen.add(item.itemId())) {

                throw new IllegalArgumentException(
                        "Duplicate item");
            }

            // Calculate cumulative total

            total = total.add(item.lineTotal());
        }

        // Convert original order amount to rupees

        BigDecimal expected =
                BigDecimal.valueOf(order.totalPaise(), 2);

        // Compare calculated and original amounts

        if (total.compareTo(expected) != 0) {

            throw new IllegalArgumentException(
                    "Total mismatch");
        }

        return total;
    }
}