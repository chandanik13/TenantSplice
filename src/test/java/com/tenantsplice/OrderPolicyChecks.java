package com.tenantsplice;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.tenantsplice.core.OrderPlanner;
import com.tenantsplice.core.OrderPolicy;
import com.tenantsplice.domain.OrderKey;
import com.tenantsplice.domain.RecoveryModel.Order;
import com.tenantsplice.domain.RecoveryModel.Scope;

public class OrderPolicyChecks {

    public static void main(String[] args) {

        UUID tenantId = UUID.randomUUID();

        UUID orderId = UUID.randomUUID();

        // Test 1: Valid PAID order

        Order paidOrder = new Order(
                tenantId,
                orderId,
                "PAID",
                50000L);

        OrderPolicy.validateForInsert(paidOrder);

        System.out.println("PAID order PASSED");

        // Test 2: Cancelled order

        Order cancelledOrder = new Order(
                tenantId,
                orderId,
                "CANCELLED",
                50000L);

        expectRejected(
                "Cancelled order",
                cancelledOrder,
                "Only PAID orders are eligible for recovery");

        // Test 3: Refunded order

        Order refundedOrder = new Order(
                tenantId,
                orderId,
                "REFUNDED",
                70000L);

        expectRejected(
                "Refunded order",
                refundedOrder,
                "Only PAID orders are eligible for recovery");

        // Test 4: Pending order

        Order pendingOrder = new Order(
                tenantId,
                orderId,
                "PENDING",
                90000L);

        expectRejected(
                "Pending order",
                pendingOrder,
                "Only PAID orders are eligible for recovery");

        // Test 5: Null order

        expectRejected(
                "Null order",
                null,
                "Order cannot be null");

        // Test 6: Planner integration

        OrderKey key = new OrderKey(
                tenantId, orderId);

        Scope scope = new Scope(
                "demo",
                tenantId,
                "bk-" + "a".repeat(32),
                List.of(orderId),
                "INC-42");

        Map<OrderKey, Order> backup =
                Map.of(key, cancelledOrder);

        Map<OrderKey, Order> live = Map.of();

        try {

            OrderPlanner.plan(
                        scope,
                        backup,
                        live,
                        ItemPlanningChecks.itemsFor(backup),
                        ItemPlanningChecks.itemsFor(live)
                );

            throw new AssertionError(
                    "Planner accepted a cancelled order");

        } catch (IllegalArgumentException e) {

            if (!"Only PAID orders are eligible for recovery"
                    .equals(e.getMessage())) {

                throw e;
            }

            System.out.println(
                    "Planner policy integration PASSED");
        }

        System.out.println(
                "All order policy checks passed.");
    }

    private static void expectRejected(
            String testName,
            Order order,
            String expectedMessage) {

        try {

            OrderPolicy.validateForInsert(order);

            throw new AssertionError(
                    testName + " was accepted");

        } catch (IllegalArgumentException e) {

            if (!expectedMessage.equals(e.getMessage())) {
                throw e;
            }

            System.out.println(
                    testName + " rejected successfully");
        }
    }
}