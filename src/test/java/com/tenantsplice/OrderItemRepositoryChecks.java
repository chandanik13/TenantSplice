package com.tenantsplice;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import com.tenantsplice.db.DatabaseConnection;
import com.tenantsplice.db.OrderItemRepository;
import com.tenantsplice.domain.OrderItem;
import com.tenantsplice.domain.OrderKey;

public class OrderItemRepositoryChecks {

    public static void main(String[] args)
            throws SQLException {

        System.out.println("=".repeat(60));
        System.out.println(
                "TenantSplice Order Item Repository Checks"
        );
        System.out.println("=".repeat(60));

        // Test 1: Invalid input
        checkNullOrderKey();

        // Test 2: Verify tenant TNT001 orders
        checkOrderItems(
                "TNT001", "ORD101", 3, "1200.00"
        );

        checkOrderItems(
                "TNT001", "ORD102", 3, "850.00"
        );

        checkOrderItems(
                "TNT001", "ORD103", 1, "150.00"
        );

        checkOrderItems(
                "TNT001", "ORD104", 1, "200.00"
        );

        // Test 3: Verify tenant TNT002 order
        checkOrderItems(
                "TNT002", "ORD101", 1, "999.00"
        );

        // Test 4: Verify tenant isolation
        checkTenantIsolation();

        // Test 5: Verify unknown order
        checkUnknownOrder();

        System.out.println("=".repeat(60));
        System.out.println(
                "All order item repository checks passed."
        );
        System.out.println("=".repeat(60));
    }

    private static void checkNullOrderKey()
            throws SQLException {

        try {

            OrderItemRepository.findByOrderKey(null);

            throw new AssertionError(
                    "Null order key was accepted"
            );

        } catch (IllegalArgumentException e) {

            System.out.println(
                    "Null order key rejected PASSED"
            );
        }
    }

    private static void checkOrderItems(
            String tenantCode,
            String orderCode,
            int expectedCount,
            String expectedAmount)
            throws SQLException {

        System.out.println();
        System.out.println("-".repeat(60));

        System.out.println(
                "Checking: " + tenantCode
                + " / " + orderCode
        );

        // Retrieve actual database identity
        OrderKey key = getOrderKey(
                tenantCode, orderCode
        );

        // Fetch order items using repository
        List<OrderItem> items =
                OrderItemRepository.findByOrderKey(key);

        // Verify number of items
        if (items.size() != expectedCount) {

            throw new AssertionError(
                    "Expected " + expectedCount
                    + " items but found "
                    + items.size()
            );
        }

        Set<UUID> itemIds = new HashSet<>();

        BigDecimal calculatedTotal = BigDecimal.ZERO;

        // Validate every retrieved item
        for (OrderItem item : items) {

            // Verify order ownership
            if (!key.equals(item.key())) {

                throw new AssertionError(
                        "Incorrect tenant or order"
                );
            }

            // Verify duplicate item IDs
            if (!itemIds.add(item.itemId())) {

                throw new AssertionError(
                        "Duplicate item detected"
                );
            }

            // Calculate total using existing OrderItem
            calculatedTotal = calculatedTotal.add(
                    item.lineTotal()
            );

            System.out.println(
                    "Item ID: " + item.itemId()
            );

            System.out.println(
                    "Quantity: " + item.quantity()
            );

            System.out.println(
                    "Item total: INR " + item.lineTotal()
            );
        }

        BigDecimal expectedTotal =
                new BigDecimal(expectedAmount);

        // Compare expected and calculated amount
        if (calculatedTotal.compareTo(expectedTotal) != 0) {

            throw new AssertionError(
                    "Amount mismatch. Expected "
                    + expectedTotal
                    + " but found "
                    + calculatedTotal
            );
        }

        System.out.println(
                "Total items: " + items.size()
        );

        System.out.println(
                "Calculated amount: INR " + calculatedTotal
        );

        System.out.println(
                tenantCode + " / "
                + orderCode + " PASSED"
        );
    }

    private static OrderKey getOrderKey(
            String tenantCode,
            String orderCode)
            throws SQLException {

        String sql = """
                SELECT
                    o.tenant_id,
                    o.order_id
                FROM public.orders o
                INNER JOIN public.tenants t
                    ON o.tenant_id = t.tenant_id
                WHERE t.tenant_code = ?
                  AND o.order_code = ?
                """;

        try (Connection connection =
                     DatabaseConnection.getConnection();

             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setString(1, tenantCode);
            statement.setString(2, orderCode);

            try (ResultSet result = statement.executeQuery()) {

                if (!result.next()) {

                    throw new AssertionError(
                            "Order not found: "
                            + tenantCode + " / " + orderCode
                    );
                }

                UUID tenantId = result.getObject(
                        "tenant_id", UUID.class
                );

                UUID orderId = result.getObject(
                        "order_id", UUID.class
                );

                return new OrderKey(
                        tenantId, orderId
                );
            }
        }
    }

    private static void checkTenantIsolation()
            throws SQLException {

        OrderKey firstKey = getOrderKey(
                "TNT001", "ORD101"
        );

        OrderKey secondKey = getOrderKey(
                "TNT002", "ORD101"
        );

        // Verify different tenants
        if (firstKey.tenantId().equals(
                secondKey.tenantId())) {

            throw new AssertionError(
                    "Expected different tenants"
            );
        }

        // Verify shared order UUID in test data
        if (!firstKey.orderId().equals(
                secondKey.orderId())) {

            throw new AssertionError(
                    "Expected matching order UUIDs in test data"
            );
        }

        List<OrderItem> firstItems =
                OrderItemRepository.findByOrderKey(firstKey);

        List<OrderItem> secondItems =
                OrderItemRepository.findByOrderKey(secondKey);

        if (firstItems.isEmpty() || secondItems.isEmpty()) {

            throw new AssertionError(
                    "Missing tenant isolation test data"
            );
        }

        for (OrderItem item : firstItems) {

            if (!firstKey.equals(item.key())) {

                throw new AssertionError(
                        "TNT001 contains unexpected items"
                );
            }
        }

        for (OrderItem item : secondItems) {

            if (!secondKey.equals(item.key())) {

                throw new AssertionError(
                        "TNT002 contains unexpected items"
                );
            }
        }

        System.out.println();
        System.out.println(
                "Cross-tenant isolation PASSED"
        );
    }

    private static void checkUnknownOrder()
            throws SQLException {

        OrderKey existingKey = getOrderKey(
                "TNT001", "ORD101"
        );

        OrderKey unknownKey = new OrderKey(
                existingKey.tenantId(),
                UUID.randomUUID()
        );

        List<OrderItem> items =
                OrderItemRepository.findByOrderKey(unknownKey);

        if (!items.isEmpty()) {

            throw new AssertionError(
                    "Unknown order returned items"
            );
        }

        System.out.println(
                "Unknown order check PASSED"
        );
    }
}