package com.tenantsplice;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.tenantsplice.db.DatabaseConnection;
import com.tenantsplice.db.OrderItemRepository;
import com.tenantsplice.db.OrderRepository;
import com.tenantsplice.domain.OrderItem;
import com.tenantsplice.domain.OrderKey;
import com.tenantsplice.domain.RecoveryModel.Order;

public class OrderItemBatchChecks {

    public static void main(String[] args)
            throws SQLException {

        System.out.println("=".repeat(60));

        System.out.println(
                "TenantSplice Batch Fetching Checks"
        );

        System.out.println("=".repeat(60));

        // Retrieve existing tenant orders
        List<Order> firstTenant =
                OrderRepository.findByTenantCode(
                        "TNT001"
                );

        List<Order> secondTenant =
                OrderRepository.findByTenantCode(
                        "TNT002"
                );

        if (firstTenant.size() != 4 ||
                secondTenant.size() != 1) {

            throw new AssertionError(
                    "Unexpected sample order count"
            );
        }

        UUID tenantA = firstTenant.getFirst().tenantId();

        UUID tenantB = secondTenant.getFirst().tenantId();

        // Obtain a reusable connection
        try (Connection connection =
                     DatabaseConnection.getConnection()) {

            // Test 1: First tenant batch
            checkBatch(
                    connection,
                    tenantA,
                    firstTenant,
                    8
            );

            // Test 2: Second tenant batch
            checkBatch(
                    connection,
                    tenantB,
                    secondTenant,
                    1
            );

            // Test 3: Empty input
            checkEmptyBatch(connection, tenantA);

            // Test 4: Duplicate IDs
            checkDuplicateIds(
                    connection,
                    tenantA,
                    firstTenant.getFirst().orderId()
            );

            // Test 5: Unknown order
            checkUnknownOrder(connection, tenantA);

            // Test 6: Tenant isolation
            checkTenantIsolation(
                    connection,
                    tenantA,
                    tenantB,
                    secondTenant.getFirst().orderId()
            );

            // Test 7: Batch size limits
            checkBatchLimit(connection, tenantA);

            // Test 8: Connection ownership
            if (connection.isClosed()
                    || !connection.isValid(5)) {

                throw new AssertionError(
                        "Repository closed the connection"
                );
            }

            System.out.println(
                    "Connection reuse PASSED"
            );
        }

        System.out.println("=".repeat(60));

        System.out.println(
                "All batch fetching checks passed."
        );

        System.out.println("=".repeat(60));
    }

    private static void checkBatch(
            Connection connection,
            UUID tenantId,
            List<Order> orders,
            int expectedItems)
            throws SQLException {

        // Extract order IDs
        List<UUID> orderIds = orders.stream()
                .map(Order::orderId)
                .toList();

        // Retrieve all items in one batch
        Map<OrderKey, List<OrderItem>> groups =
                OrderItemRepository.findByOrderIds(
                        connection,
                        tenantId,
                        orderIds
                );

        if (groups.size() != orders.size()) {

            throw new AssertionError(
                    "Incorrect number of order groups"
            );
        }

        int totalItems = 0;

        for (Order order : orders) {

            OrderKey key = new OrderKey(
                    tenantId,
                    order.orderId()
            );

            List<OrderItem> batchItems =
                    groups.get(key);

            if (batchItems == null) {

                throw new AssertionError(
                        "Missing order group"
                );
            }

            // Retrieve using original method
            List<OrderItem> singleItems =
                    OrderItemRepository.findByOrderKey(
                            key
                    );

            // Compare original and optimized results
            if (batchItems.size() != singleItems.size()
                    || !new HashSet<>(batchItems)
                    .equals(new HashSet<>(singleItems))) {

                throw new AssertionError(
                        "Single and batch results differ"
                );
            }

            // Verify item ownership
            for (OrderItem item : batchItems) {

                if (!key.equals(item.key())) {

                    throw new AssertionError(
                            "Incorrect item ownership"
                    );
                }
            }

            totalItems += batchItems.size();
        }

        if (totalItems != expectedItems) {

            throw new AssertionError(
                    "Expected " + expectedItems
                    + " items but found "
                    + totalItems
            );
        }

        System.out.println();

        System.out.println(
                "Orders fetched: " + groups.size()
        );

        System.out.println(
                "Items fetched: " + totalItems
        );

        System.out.println(
                "Batch retrieval PASSED"
        );

        System.out.println(
                "Single vs batch comparison PASSED"
        );
    }

    private static void checkEmptyBatch(
            Connection connection,
            UUID tenantId)
            throws SQLException {

        Map<OrderKey, List<OrderItem>> result =
                OrderItemRepository.findByOrderIds(
                        connection,
                        tenantId,
                        List.of()
                );

        if (!result.isEmpty()) {

            throw new AssertionError(
                    "Empty input returned data"
            );
        }

        System.out.println(
                "Empty batch PASSED"
        );
    }

    private static void checkDuplicateIds(
            Connection connection,
            UUID tenantId,
            UUID orderId)
            throws SQLException {

        List<UUID> duplicateIds = List.of(
                orderId,
                orderId,
                orderId
        );

        Map<OrderKey, List<OrderItem>> result =
                OrderItemRepository.findByOrderIds(
                        connection,
                        tenantId,
                        duplicateIds
                );

        OrderKey key = new OrderKey(
                tenantId,
                orderId
        );

        List<OrderItem> expected =
                OrderItemRepository.findByOrderKey(key);

        if (result.size() != 1
                || !expected.equals(result.get(key))) {

            throw new AssertionError(
                    "Duplicate IDs handled incorrectly"
            );
        }

        System.out.println(
                "Duplicate order IDs PASSED"
        );
    }

    private static void checkUnknownOrder(
            Connection connection,
            UUID tenantId)
            throws SQLException {

        UUID unknownId = UUID.randomUUID();

        OrderKey key = new OrderKey(
                tenantId,
                unknownId
        );

        Map<OrderKey, List<OrderItem>> result =
                OrderItemRepository.findByOrderIds(
                        connection,
                        tenantId,
                        List.of(unknownId)
                );

        if (result.size() != 1
                || !result.containsKey(key)
                || !result.get(key).isEmpty()) {

            throw new AssertionError(
                    "Unknown order handling failed"
            );
        }

        System.out.println(
                "Unknown order PASSED"
        );
    }

    private static void checkTenantIsolation(
            Connection connection,
            UUID tenantA,
            UUID tenantB,
            UUID sharedOrderId)
            throws SQLException {

        if (tenantA.equals(tenantB)) {

            throw new AssertionError(
                    "Expected different tenants"
            );
        }

        OrderKey firstKey = new OrderKey(
                tenantA,
                sharedOrderId
        );

        OrderKey secondKey = new OrderKey(
                tenantB,
                sharedOrderId
        );

        Map<OrderKey, List<OrderItem>> firstResult =
                OrderItemRepository.findByOrderIds(
                        connection,
                        tenantA,
                        List.of(sharedOrderId)
                );

        Map<OrderKey, List<OrderItem>> secondResult =
                OrderItemRepository.findByOrderIds(
                        connection,
                        tenantB,
                        List.of(sharedOrderId)
                );

        if (!firstResult.containsKey(firstKey)
                || !secondResult.containsKey(secondKey)
                || firstResult.containsKey(secondKey)
                || secondResult.containsKey(firstKey)) {

            throw new AssertionError(
                    "Cross-tenant order group detected"
            );
        }

        // Verify known sample data
        if (firstResult.get(firstKey).size() != 3
                || secondResult.get(secondKey).size() != 1) {

            throw new AssertionError(
                    "Unexpected tenant item counts"
            );
        }

        for (OrderItem item : firstResult.get(firstKey)) {

            if (!firstKey.equals(item.key())) {

                throw new AssertionError(
                        "Wrong item returned for tenant A"
                );
            }
        }

        for (OrderItem item : secondResult.get(secondKey)) {

            if (!secondKey.equals(item.key())) {

                throw new AssertionError(
                        "Wrong item returned for tenant B"
                );
            }
        }

        System.out.println(
                "Batch tenant isolation PASSED"
        );
    }

    private static void checkBatchLimit(
            Connection connection,
            UUID tenantId)
            throws SQLException {

        List<UUID> ids = new ArrayList<>();

        // Generate 100 distinct test IDs
        for (int i = 1; i <= 100; i++) {

            ids.add(new UUID(0L, i));
        }

        Map<OrderKey, List<OrderItem>> result =
                OrderItemRepository.findByOrderIds(
                        connection,
                        tenantId,
                        ids
                );

        if (result.size() != 100) {

            throw new AssertionError(
                    "Valid batch of 100 was rejected"
            );
        }

        System.out.println(
                "100 order limit PASSED"
        );

        // Add one more ID
        ids.add(new UUID(0L, 101));

        try {

            OrderItemRepository.findByOrderIds(
                    connection,
                    tenantId,
                    ids
            );

            throw new AssertionError(
                    "Batch larger than 100 accepted"
            );

        } catch (IllegalArgumentException e) {

            if (!"Maximum 100 orders per batch"
                    .equals(e.getMessage())) {

                throw e;
            }

            System.out.println(
                    "Oversized batch rejected PASSED"
            );
        }
    }
}