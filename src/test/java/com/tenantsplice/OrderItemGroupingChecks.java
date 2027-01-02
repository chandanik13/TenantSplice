package com.tenantsplice;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.tenantsplice.domain.OrderItem;
import com.tenantsplice.domain.OrderKey;

public class OrderItemGroupingChecks {

    public static void main(String[] args) {

        System.out.println("=".repeat(60));

        System.out.println(
                "TenantSplice Order Item Grouping Checks"
        );

        System.out.println("=".repeat(60));

        // Create two tenants
        UUID tenantA = UUID.randomUUID();
        UUID tenantB = UUID.randomUUID();

        // Create order IDs
        UUID order101 = UUID.randomUUID();
        UUID order102 = UUID.randomUUID();

        // Create composite order keys
        OrderKey key1 = new OrderKey(
                tenantA, order101
        );

        OrderKey key2 = new OrderKey(
                tenantA, order102
        );

        OrderKey key3 = new OrderKey(
                tenantB, order101
        );

        // Create sample order items
        OrderItem keyboard = new OrderItem(
                key1,
                UUID.randomUUID(),
                1,
                50_000L
        );

        OrderItem mouse = new OrderItem(
                key1,
                UUID.randomUUID(),
                1,
                30_000L
        );

        OrderItem usbHub = new OrderItem(
                key1,
                UUID.randomUUID(),
                1,
                40_000L
        );

        OrderItem headphone = new OrderItem(
                key2,
                UUID.randomUUID(),
                1,
                50_000L
        );

        OrderItem cable = new OrderItem(
                key2,
                UUID.randomUUID(),
                1,
                15_000L
        );

        OrderItem speaker = new OrderItem(
                key3,
                UUID.randomUUID(),
                1,
                99_900L
        );

        // Store all items in a single list
        List<OrderItem> allItems = List.of(
                keyboard,
                mouse,
                usbHub,
                headphone,
                cable,
                speaker
        );

        // Create HashMap for grouping items
        Map<OrderKey, List<OrderItem>> itemsByOrder =
                new HashMap<>();

       // Group order items using computeIfAbsent

        for (OrderItem item : allItems) {

            OrderKey key = item.key();

            itemsByOrder
                    .computeIfAbsent(
                            key,
                            k -> new ArrayList<>()
                    )
                    .add(item);
        }

        // Display grouping results
        System.out.println(
                "Total items: " + allItems.size()
        );

        System.out.println(
                "Total order groups: " + itemsByOrder.size()
        );

        System.out.println(
                "Tenant A / Order 101: "
                + itemsByOrder.get(key1).size()
        );

        System.out.println(
                "Tenant A / Order 102: "
                + itemsByOrder.get(key2).size()
        );

        System.out.println(
                "Tenant B / Order 101: "
                + itemsByOrder.get(key3).size()
        );

        // Verify number of groups
        if (itemsByOrder.size() != 3) {

            throw new AssertionError(
                    "Incorrect number of order groups"
            );
        }

        // Verify first order
        if (!List.of(keyboard, mouse, usbHub)
                .equals(itemsByOrder.get(key1))) {

            throw new AssertionError(
                    "Incorrect items for first order"
            );
        }

        // Verify second order
        if (!List.of(headphone, cable)
                .equals(itemsByOrder.get(key2))) {

            throw new AssertionError(
                    "Incorrect items for second order"
            );
        }

        // Verify third order
        if (!List.of(speaker)
                .equals(itemsByOrder.get(key3))) {

            throw new AssertionError(
                    "Incorrect items for third order"
            );
        }

        // Verify record-based key equality
        OrderKey sameKey = new OrderKey(
                tenantA, order101
        );

        if (!itemsByOrder.containsKey(sameKey)) {

            throw new AssertionError(
                    "OrderKey equality check failed"
            );
        }

        System.out.println(
                "Order grouping PASSED"
        );

        System.out.println(
                "Tenant separation PASSED"
        );

        System.out.println(
                "OrderKey equality PASSED"
        );

        System.out.println("=".repeat(60));

        System.out.println(
                "All grouping checks passed."
        );
    }
}