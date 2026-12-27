package com.tenantsplice;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import com.tenantsplice.core.OrderBalanceValidator;
import com.tenantsplice.domain.OrderItem;
import com.tenantsplice.domain.OrderKey;
import com.tenantsplice.domain.RecoveryModel.Order;

public class OrderBalanceChecks {

    public static void main(String[] args) {

        UUID tenant = UUID.randomUUID();

        UUID id = UUID.randomUUID();

        // Create order of Rs. 1000

        Order order = new Order(
                tenant,
                id,
                "PAID",
                100_000L);

        OrderKey key = new OrderKey(tenant, id);

        // Create first item

        OrderItem a = new OrderItem(
                key,
                UUID.randomUUID(),
                2,
                25_025L);

        // Create second item

        OrderItem b = new OrderItem(
                key,
                UUID.randomUUID(),
                1,
                49_950L);

        // Test 1: Correct total

        BigDecimal total =
                OrderBalanceValidator.validate(
                        order, List.of(a, b));

        if (total.compareTo(
                new BigDecimal("1000.00")) != 0) {

            throw new AssertionError(
                    "Unexpected total " + total);
        }

        System.out.println(
                "Valid total PASSED: " + total);

        // Test 2: One paisa difference

        OrderItem cheaper = new OrderItem(
                key,
                b.itemId(),
                1,
                49_949L);

        reject(
                order,
                List.of(a, cheaper),
                "Total mismatch");

        // Test 3: Different tenant

        OrderKey otherKey = new OrderKey(
                UUID.randomUUID(), id);

        OrderItem other = new OrderItem(
                otherKey,
                b.itemId(),
                1,
                49_950L);

        reject(
                order,
                List.of(a, other),
                "Wrong tenant or order");

        // Test 4: Duplicate item

        reject(
                order,
                List.of(a, a),
                "Duplicate item");

        // Test 5: Empty item list

        reject(
                order,
                List.of(),
                "No items");
    }

    private static void reject(
            Order order,
            List<OrderItem> items,
            String reason) {

        try {

            OrderBalanceValidator.validate(
                    order, items);

            throw new AssertionError(
                    "Expected rejection: " + reason);

        } catch (IllegalArgumentException e) {

            if (!reason.equals(e.getMessage())) {
                throw e;
            }

            System.out.println(reason + " rejected");
        }
    }
}