package com.tenantsplice;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.tenantsplice.core.OrderPlanner;
import com.tenantsplice.domain.OrderItem;
import com.tenantsplice.domain.OrderKey;
import com.tenantsplice.domain.RecoveryModel.*;
import com.tenantsplice.domain.RecoveryModel.Action;
import com.tenantsplice.domain.RecoveryModel.Order;
import com.tenantsplice.domain.RecoveryModel.Scope;

public class ItemPlanningChecks {

    // Generate matching items for existing test orders
    static Map<OrderKey, List<OrderItem>> itemsFor(
            Map<OrderKey, Order> orders) {

        Map<OrderKey, List<OrderItem>> items =
                new HashMap<>();

        orders.forEach((key, order) -> {

            if (order != null) {

                items.put(
                        key,
                        List.of(
                                new OrderItem(
                                        key,
                                        key.orderId(),
                                        1,
                                        order.totalPaise()
                                )
                        )
                );
            }
        });

        return items;
    }

    public static void main(String[] args) {

        UUID tenant = UUID.randomUUID();

        UUID id = UUID.randomUUID();

        OrderKey key = new OrderKey(tenant, id);

        Scope scope = new Scope(
                "local",
                tenant,
                "B1",
                List.of(id),
                "I1"
        );

        // Create order of INR 1200
        var orders = Map.of(
                key,
                new Order(
                        tenant,
                        id,
                        "PAID",
                        120_000L
                )
        );

        // First item of INR 500
        var a = new OrderItem(
                key,
                UUID.randomUUID(),
                1,
                50_000L
        );

        // Second item of INR 700
        var b = new OrderItem(
                key,
                UUID.randomUUID(),
                1,
                70_000L
        );

        // Original backup items
        var saved = Map.of(
                key,
                List.of(a, b)
        );

        // Same total but different quantity and price
        var changed = new OrderItem(
                key,
                b.itemId(),
                2,
                35_000L
        );

        // Define test cases
        Map<List<OrderItem>, Action> cases = Map.of(

                List.of(b, a),
                Action.SKIP,

                List.of(a),
                Action.CONFLICT,

                List.of(a, changed),
                Action.CONFLICT,

                List.of(),
                Action.CONFLICT
        );

        // Execute all test cases
        cases.forEach((live, expected) -> {

            var steps = OrderPlanner.plan(
                    scope,
                    orders,
                    orders,
                    saved,
                    Map.of(key, live)
            );

            if (steps.size() != 1 ||
                    steps.getFirst().action() != expected) {

                throw new AssertionError(
                        "Expected " + expected
                        + ", got " + steps
                );
            }
        });

        System.out.println(
                "Item planning checks passed"
        );
    }
}