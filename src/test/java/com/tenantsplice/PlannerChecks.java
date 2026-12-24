package com.tenantsplice;

import java.util.Map;
import java.util.UUID;
import java.util.HashMap;
import java.util.List;
import java.util.ArrayList;

import com.tenantsplice.core.OrderPlanner;
import com.tenantsplice.core.OrderPlanner.Action;
import com.tenantsplice.domain.OrderKey;

public class PlannerChecks {

    public static void main(String[] args) {

        // Single order test cases

        check("Missing live order",
                OrderPlanner.compareOrder("500", null),
                Action.INSERT);

        check("Identical orders",
                OrderPlanner.compareOrder("700", "700"),
                Action.SKIP);

        check("Modified order",
                OrderPlanner.compareOrder("900", "1200"),
                Action.CONFLICT);

        check("Missing backup order",
                OrderPlanner.compareOrder(null, null),
                Action.ABSENT);

        check("Live-only order",
                OrderPlanner.compareOrder(null, "800"),
                Action.ABSENT);

        // Backup orders

        Map<Integer, String> backupOrders = new HashMap<>();

        backupOrders.put(101, "500");
        backupOrders.put(102, "700");
        backupOrders.put(103, "900");

        // Live orders

        Map<Integer, String> liveOrders = new HashMap<>();

        liveOrders.put(102, "700");
        liveOrders.put(103, "1200");
        liveOrders.put(105, "1500");

        // Requested order IDs

        List<Integer> requestedIds = new ArrayList<>();

        requestedIds.add(101);
        requestedIds.add(102);
        requestedIds.add(103);
        requestedIds.add(104);

        // Compare multiple orders

        Map<Integer, Action> result =
                OrderPlanner.compareOrders(
                        backupOrders,
                        liveOrders,
                        requestedIds);

        System.out.println(result);

        // Multiple order test cases

        check("Order 101",
                result.get(101),
                Action.INSERT);

        check("Order 102",
                result.get(102),
                Action.SKIP);

        check("Order 103",
                result.get(103),
                Action.CONFLICT);

        check("Order 104",
                result.get(104),
                Action.ABSENT);

        // Check unrequested orders

        if (result.size() != 4 || result.containsKey(105)) {
            throw new AssertionError(
                    "Unrequested order was processed");
        }

        System.out.println("Order scope check PASSED");

        // Check duplicate order ID

        try {
            requestedIds.add(101);

            OrderPlanner.compareOrders(
                    backupOrders,
                    liveOrders,
                    requestedIds);

            throw new AssertionError(
                    "Duplicate order ID was accepted");

        } catch (IllegalArgumentException e) {

            if (!"Duplicate order ID: 101".equals(e.getMessage())) {
                throw e;
            }

            System.out.println("Duplicate ID check PASSED");
        }
        // Create two tenants

UUID tenantA = UUID.fromString(
        "aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa");

UUID tenantB = UUID.fromString(
        "bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb");

// Same order ID for both tenants

UUID order101 = UUID.fromString(
        "00000000-0000-4000-8000-000000000101");

// Create composite keys

OrderKey keyA = new OrderKey(tenantA, order101);

OrderKey keyB = new OrderKey(tenantB, order101);

// Create backup and live maps

Map<OrderKey, String> tenantBackup = new HashMap<>();

Map<OrderKey, String> tenantLive = new HashMap<>();

// Both tenants have order 101 in backup

tenantBackup.put(keyA, "500");

tenantBackup.put(keyB, "700");

// Only tenant B has order 101 in live data

tenantLive.put(keyB, "700");

// Request tenant A's order

List<UUID> tenantRequestedIds = List.of(order101);

Map<OrderKey, Action> tenantResult =
        OrderPlanner.compareTenantOrders(
                tenantA,
                tenantBackup,
                tenantLive,
                tenantRequestedIds);

// Verify tenant A

check("Tenant A missing order",
        tenantResult.get(keyA),
        Action.INSERT);

// Verify tenant B is excluded

if (tenantResult.containsKey(keyB)
        || tenantResult.size() != 1) {

    throw new AssertionError(
            "Tenant isolation failed");
}

System.out.println("Tenant isolation check PASSED");

// Verify tenant B independently

Map<OrderKey, Action> tenantBResult =
        OrderPlanner.compareTenantOrders(
                tenantB,
                tenantBackup,
                tenantLive,
                tenantRequestedIds);

check("Tenant B existing order",
        tenantBResult.get(keyB),
        Action.SKIP);

// Verify both keys exist independently

if (tenantBackup.size() != 2) {

    throw new AssertionError(
            "Composite key check failed");
}

System.out.println("Composite key check PASSED");

        System.out.println("All planner checks passed.");
    }

    // Reusable testing method

    private static void check(
            String testName,
            Action actual,
            Action expected) {

        if (actual != expected) {

            throw new AssertionError(
                    testName + " failed. Expected "
                    + expected + " but received " + actual);
        }

        System.out.println(testName + " PASSED");
    }
}