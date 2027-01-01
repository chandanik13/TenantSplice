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

    // Calculate the total after ownership
    // and duplicate validation

    public static BigDecimal calculateTotal(

            Order order,

            List<OrderItem> items

    ) {

        if (items.isEmpty()) {

            throw new IllegalArgumentException(
                    "No items"
            );
        }

        OrderKey expectedKey = new OrderKey(
                order.tenantId(),
                order.orderId()
        );

        Set<UUID> seen = new HashSet<>();

        BigDecimal total = BigDecimal.ZERO;

        for (OrderItem item : items) {

            // Verify tenant and order

            if (!expectedKey.equals(item.key())) {

                throw new IllegalArgumentException(
                        "Wrong tenant or order"
                );
            }

            // Reject duplicate items

            if (!seen.add(item.itemId())) {

                throw new IllegalArgumentException(
                        "Duplicate item"
                );
            }

            // Calculate cumulative total

            total = total.add(item.lineTotal());
        }

        return total;
    }


    // Strict validation for recovery operations

    public static BigDecimal validate(

            Order order,

            List<OrderItem> items

    ) {

        BigDecimal total =
                calculateTotal(order, items);

        BigDecimal expected =
                BigDecimal.valueOf(
                        order.totalPaise(),
                        2
                );

        if (total.compareTo(expected) != 0) {

            throw new IllegalArgumentException(
                    "Total mismatch"
            );
        }

        return total;
    }
}