package com.tenantsplice;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.tenantsplice.core.OrderPlanner;
import com.tenantsplice.core.RecoverySummary;
import com.tenantsplice.domain.OrderKey;
import com.tenantsplice.domain.RecoveryModel.Action;
import com.tenantsplice.domain.RecoveryModel.Order;
import com.tenantsplice.domain.RecoveryModel.Scope;
import com.tenantsplice.domain.RecoveryModel.Step;

public class RecoverySummaryChecks {

    public static void main(String[] args) {

        // Test 1: Mixed recovery actions

        List<Step> steps = new ArrayList<>();

        steps.add(new Step(UUID.randomUUID(), Action.INSERT));

        steps.add(new Step(UUID.randomUUID(), Action.INSERT));

        steps.add(new Step(UUID.randomUUID(), Action.SKIP));

        steps.add(new Step(UUID.randomUUID(), Action.CONFLICT));

        steps.add(new Step(UUID.randomUUID(), Action.ABSENT));

        RecoverySummary summary =
                RecoverySummary.generate(steps);

        summary.displaySummary();

        RecoverySummary expected =
                new RecoverySummary(5, 2, 1, 1, 1);

        if (!summary.equals(expected)) {

            throw new AssertionError(
                    "Mixed summary calculation failed");
        }

        System.out.println("Mixed summary PASSED");

        // Test 2: Empty list

        RecoverySummary emptySummary =
                RecoverySummary.generate(List.of());

        if (!emptySummary.equals(
                new RecoverySummary(0, 0, 0, 0, 0))) {

            throw new AssertionError(
                    "Empty summary failed");
        }

        System.out.println("Empty summary PASSED");

        // Test 3: Negative count

        try {

            new RecoverySummary(5, -1, 3, 2, 1);

            throw new AssertionError(
                    "Negative count accepted");

        } catch (IllegalArgumentException e) {

            if (!"Counts cannot be negative"
                    .equals(e.getMessage())) {

                throw e;
            }

            System.out.println(
                    "Negative count check PASSED");
        }

        // Test 4: Incorrect total

        try {

            new RecoverySummary(10, 2, 1, 1, 1);

            throw new AssertionError(
                    "Incorrect total accepted");

        } catch (IllegalArgumentException e) {

            if (!"Invalid recovery summary"
                    .equals(e.getMessage())) {

                throw e;
            }

            System.out.println(
                    "Total validation PASSED");
        }

        // Test 5: Integration with OrderPlanner

        UUID tenantId = UUID.randomUUID();

        UUID orderId = UUID.randomUUID();

        OrderKey key = new OrderKey(
                tenantId, orderId);

        Order order = new Order(
                tenantId,
                orderId,
                "PAID",
                50000L);

        Scope scope = new Scope(
                "demo",
                tenantId,
                "bk-" + "a".repeat(32),
                List.of(orderId),
                "INC-42");

        Map<OrderKey, Order> backup =
                Map.of(key, order);

        Map<OrderKey, Order> live =
                Map.of();

        List<Step> plannedSteps =
                OrderPlanner.plan(
                                scope,
                                backup,
                                live,
                                ItemPlanningChecks.itemsFor(backup),
                                ItemPlanningChecks.itemsFor(live)
                        );

        RecoverySummary plannerSummary =
                RecoverySummary.generate(plannedSteps);

        if (!plannerSummary.equals(
                new RecoverySummary(1, 1, 0, 0, 0))) {

            throw new AssertionError(
                    "Planner integration failed");
        }

        System.out.println(
                "Planner summary integration PASSED");

        System.out.println(
                "All recovery summary checks passed.");
    }
}