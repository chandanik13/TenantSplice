package com.tenantsplice;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.tenantsplice.core.OrderPlanner;
import com.tenantsplice.domain.OrderKey;
import com.tenantsplice.domain.RecoveryModel.Action;
import com.tenantsplice.domain.RecoveryModel.Order;
import com.tenantsplice.domain.RecoveryModel.Scope;
import com.tenantsplice.domain.RecoveryModel.Step;


public class TypedPlannerChecks {

    public static void main(String[] args) {

        UUID tenantA = UUID.randomUUID();

        UUID tenantB = UUID.randomUUID();

        UUID orderId = UUID.randomUUID();

        OrderKey keyA = new OrderKey(
                tenantA, orderId);

        OrderKey keyB = new OrderKey(
                tenantB, orderId);

        Order paid = new Order(
                tenantA,
                orderId,
                "PAID",
                50000L);

        Order other = new Order(
                tenantB,
                orderId,
                "PAID",
                70000L);

        Scope scope = new Scope(
                "demo",
                tenantA,
                "bk-" + "a".repeat(32),
                List.of(orderId),
                "INC-42");

        Map<OrderKey, Order> backup =
                Map.of(keyA, paid);

        Map<OrderKey, Order> live =
                new HashMap<>();

        live.put(keyB, other);

        // Test 1: Missing live order

        check(scope, backup, live, Action.INSERT);

        // Test 2: Identical order

        live.put(keyA, new Order(
                tenantA,
                orderId,
                "PAID",
                50000L));

        check(scope, backup, live, Action.SKIP);

        // Test 3: Modified status

        live.put(keyA, new Order(
                tenantA,
                orderId,
                "CANCELLED",
                50000L));

        check(scope, backup, live, Action.CONFLICT);

        // Test 4: Missing backup order

        check(scope,
                Map.of(keyB, other),
                live,
                Action.ABSENT);

        // Test 5: Incorrect tenant mapping

        live.put(keyA, other);

        try {

            OrderPlanner.plan(
                        scope,
                        backup,
                        live,
                        ItemPlanningChecks.itemsFor(backup),
                        ItemPlanningChecks.itemsFor(live)
                );

            throw new AssertionError(
                    "Wrong tenant accepted");

        } catch (IllegalArgumentException e) {

            if (!"Order does not match its key"
                    .equals(e.getMessage())) {

                throw e;
            }

            System.out.println(
                    "Wrong tenant rejected");
        }

        System.out.println(
                "All typed planner checks passed.");
    }

    private static void check(
            Scope scope,
            Map<OrderKey, Order> backup,
            Map<OrderKey, Order> live,
            Action expected) {

        List<Step> actual =
                OrderPlanner.plan(
                        scope,
                        backup,
                        live,
                        ItemPlanningChecks.itemsFor(backup),
                        ItemPlanningChecks.itemsFor(live)
                );

        Step wanted = new Step(
                scope.orderIds().get(0),
                expected);

        if (!actual.equals(List.of(wanted))) {

            throw new AssertionError(
                    "Expected " + wanted
                    + " but received " + actual);
        }

        System.out.println(expected + " PASSED");
    }
}