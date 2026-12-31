package com.tenantsplice;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import com.tenantsplice.db.DatabaseConnection;
import com.tenantsplice.db.OrderRepository;
import com.tenantsplice.domain.RecoveryModel.Order;

public class OrderRepositoryChecks {

    public static void main(String[] args)
            throws SQLException {

        System.out.println("=".repeat(50));
        System.out.println("TenantSplice Order Repository Checks");
        System.out.println("=".repeat(50));

        // Test 1: Null tenant code
        checkInvalidTenant(null);

        // Test 2: Empty tenant code
        checkInvalidTenant("");

        // Test 3: Blank tenant code
        checkInvalidTenant("   ");

        // Test 4: First tenant
        checkTenantOrders("TNT001");

        // Test 5: Second tenant
        checkTenantOrders("TNT002");

        // Test 6: Unknown tenant
        checkUnknownTenant();

        System.out.println("=".repeat(50));
        System.out.println("All repository checks passed.");
        System.out.println("=".repeat(50));
    }

    private static void checkInvalidTenant(
            String tenantCode) throws SQLException {

        try {

            OrderRepository.findByTenantCode(tenantCode);

            throw new AssertionError(
                    "Invalid tenant code was accepted"
            );

        } catch (IllegalArgumentException e) {

            System.out.println(
                    "Invalid tenant code rejected: ["
                    + tenantCode + "] PASSED"
            );
        }
    }

    private static void checkTenantOrders(
            String tenantCode) throws SQLException {

        System.out.println();
        System.out.println("Checking tenant: " + tenantCode);

        UUID expectedTenantId = getTenantId(tenantCode);

        if (expectedTenantId == null) {

            throw new AssertionError(
                    "Test tenant does not exist: " + tenantCode
            );
        }

        Set<UUID> expectedOrderIds =
                getExpectedOrderIds(expectedTenantId);

        if (expectedOrderIds.isEmpty()) {

            throw new AssertionError(
                    "Test data missing for " + tenantCode
            );
        }

        List<Order> orders =
                OrderRepository.findByTenantCode(tenantCode);

        Set<UUID> actualOrderIds = new HashSet<>();

        System.out.println(
                "Total orders fetched: " + orders.size()
        );

        for (Order order : orders) {

            // Verify tenant isolation
            if (!expectedTenantId.equals(order.tenantId())) {

                throw new AssertionError(
                        "Cross-tenant order detected"
                );
            }

            // Verify duplicate orders
            if (!actualOrderIds.add(order.orderId())) {

                throw new AssertionError(
                        "Duplicate order detected"
                );
            }

            // Display order information
            System.out.println("-".repeat(40));

            System.out.println(
                    "Order ID: " + order.orderId()
            );

            System.out.println(
                    "Status: " + order.status()
            );

            System.out.println(
                    "Total Paise: " + order.totalPaise()
            );
        }

        // Verify all expected orders were returned
        if (!expectedOrderIds.equals(actualOrderIds)) {

            throw new AssertionError(
                    "Missing or unexpected orders for "
                    + tenantCode
            );
        }

        System.out.println(
                tenantCode + " order retrieval PASSED"
        );

        System.out.println(
                tenantCode + " tenant isolation PASSED"
        );
    }

    private static UUID getTenantId(
            String tenantCode) throws SQLException {

        String sql = """
                SELECT tenant_id
                FROM public.tenants
                WHERE tenant_code = ?
                """;

        try (Connection connection =
                     DatabaseConnection.getConnection();

             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setString(1, tenantCode);

            try (ResultSet result = statement.executeQuery()) {

                if (result.next()) {

                    return result.getObject(
                            "tenant_id", UUID.class
                    );
                }

                return null;
            }
        }
    }

    private static Set<UUID> getExpectedOrderIds(
            UUID tenantId) throws SQLException {

        Set<UUID> orderIds = new HashSet<>();

        String sql = """
                SELECT order_id
                FROM public.orders
                WHERE tenant_id = ?
                """;

        try (Connection connection =
                     DatabaseConnection.getConnection();

             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setObject(1, tenantId);

            try (ResultSet result = statement.executeQuery()) {

                while (result.next()) {

                    orderIds.add(
                            result.getObject(
                                    "order_id", UUID.class
                            )
                    );
                }
            }
        }

        return orderIds;
    }

    private static void checkUnknownTenant()
            throws SQLException {

        String unknownCode = "TNT999999999";

        if (getTenantId(unknownCode) != null) {

            throw new AssertionError(
                    "Choose an unused tenant code for this test"
            );
        }

        List<Order> orders =
                OrderRepository.findByTenantCode(unknownCode);

        if (!orders.isEmpty()) {

            throw new AssertionError(
                    "Unknown tenant returned orders"
            );
        }

        System.out.println();
        System.out.println("Unknown tenant check PASSED");
    }
}