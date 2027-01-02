package com.tenantsplice;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.tenantsplice.core.OrderBalanceValidator;
import com.tenantsplice.db.DatabaseConnection;
import com.tenantsplice.db.OrderItemRepository;
import com.tenantsplice.db.OrderRepository;
import com.tenantsplice.domain.OrderItem;
import com.tenantsplice.domain.OrderKey;
import com.tenantsplice.domain.RecoveryModel.Order;

public class DatabaseOrderBalanceChecks {

    public static void main(String[] args)
            throws SQLException {

        System.out.println("=".repeat(60));

        System.out.println(
                "TenantSplice Consistent Snapshot Checks"
        );

        System.out.println("=".repeat(60));

        // Create a single database connection
        try (Connection connection =
                     DatabaseConnection.getConnection()) {

            // Configure read-only transaction
            connection.setReadOnly(true);

            // Configure transaction isolation
            connection.setTransactionIsolation(
                    Connection.TRANSACTION_REPEATABLE_READ
            );

            // Disable automatic commits
            connection.setAutoCommit(false);

            try {

                // Verify PostgreSQL transaction settings
                verifyTransactionSettings(connection);

                // Validate first tenant
                BigDecimal firstTenantTotal =
                        validateTenantOrders(
                                connection,
                                "TNT001",
                                4,
                                8,
                                "2400.00"
                        );

                // Validate second tenant
                BigDecimal secondTenantTotal =
                        validateTenantOrders(
                                connection,
                                "TNT002",
                                1,
                                1,
                                "999.00"
                        );

                // Calculate combined amount
                BigDecimal grandTotal =
                        firstTenantTotal.add(
                                secondTenantTotal
                        );

                // Verify grand total
                if (grandTotal.compareTo(
                        new BigDecimal("3399.00")) != 0) {

                    throw new AssertionError(
                            "Incorrect grand total"
                    );
                }

                // Successfully complete transaction
                connection.commit();

                System.out.println();
                System.out.println("=".repeat(60));

                System.out.println(
                        "TNT001 Total: INR "
                        + firstTenantTotal
                );

                System.out.println(
                        "TNT002 Total: INR "
                        + secondTenantTotal
                );

                System.out.println(
                        "Grand Total: INR "
                        + grandTotal
                );

                System.out.println(
                        "Transaction committed successfully."
                );

                System.out.println(
                        "All snapshot balance checks passed."
                );

                System.out.println("=".repeat(60));

            } catch (SQLException |
                     RuntimeException |
                     AssertionError e) {

                // Roll back failed transaction
                try {

                    connection.rollback();

                    System.err.println(
                            "Transaction rolled back."
                    );

                } catch (SQLException rollbackError) {

                    e.addSuppressed(rollbackError);
                }

                // Preserve original failure
                throw e;
            }
        }
    }


    // ==================================================
    // VERIFY TRANSACTION SETTINGS
    // ==================================================

    private static void verifyTransactionSettings(
            Connection connection)
            throws SQLException {

        if (connection.getAutoCommit()) {

            throw new AssertionError(
                    "AutoCommit must be disabled"
            );
        }

        String sql = """
                SELECT
                    current_setting(
                        'transaction_isolation'
                    ) AS isolation_level,

                    current_setting(
                        'transaction_read_only'
                    ) AS read_only,

                    pg_backend_pid() AS connection_id
                """;

        try (PreparedStatement statement =
                     connection.prepareStatement(sql);

             ResultSet result =
                     statement.executeQuery()) {

            if (!result.next()) {

                throw new IllegalStateException(
                        "Transaction settings unavailable"
                );
            }

            String isolationLevel =
                    result.getString("isolation_level");

            String readOnly =
                    result.getString("read_only");

            int connectionId =
                    result.getInt("connection_id");

            // Verify actual PostgreSQL isolation level
            if (!"repeatable read".equalsIgnoreCase(
                    isolationLevel)) {

                throw new AssertionError(
                        "Incorrect transaction isolation"
                );
            }

            // Verify actual read-only mode
            if (!"on".equalsIgnoreCase(readOnly)) {

                throw new AssertionError(
                        "Read-only mode is disabled"
                );
            }

            System.out.println(
                    "Connection ID: " + connectionId
            );

            System.out.println(
                    "Isolation Level: " + isolationLevel
            );

            System.out.println(
                    "Read-only: " + readOnly
            );

            System.out.println(
                    "AutoCommit: "
                    + connection.getAutoCommit()
            );

            System.out.println(
                    "Transaction configuration PASSED"
            );
        }
    }


    // ==================================================
    // VALIDATE TENANT ORDERS
    // ==================================================

    private static BigDecimal validateTenantOrders(
            Connection connection,
            String tenantCode,
            int expectedOrderCount,
            int expectedItemCount,
            String expectedAmount)
            throws SQLException {

        System.out.println();

        System.out.println(
                "Validating tenant: " + tenantCode
        );

        System.out.println("-".repeat(60));

        // Fetch orders using shared connection
        List<Order> orders =
                OrderRepository.findByTenantCode(
                        connection,
                        tenantCode
                );

        // Verify order count
        if (orders.size() != expectedOrderCount) {

            throw new AssertionError(
                    "Unexpected order count for "
                    + tenantCode
            );
        }

        if (orders.isEmpty()) {

            throw new AssertionError(
                    "No test orders available"
            );
        }

        UUID tenantId =
                orders.getFirst().tenantId();

        // Verify tenant consistency
        for (Order order : orders) {

            if (!tenantId.equals(order.tenantId())) {

                throw new AssertionError(
                        "Mixed tenant orders detected"
                );
            }
        }

        // Extract order IDs
        List<UUID> orderIds = orders.stream()
                .map(Order::orderId)
                .toList();

        // Batch fetch using the same connection
        Map<OrderKey, List<OrderItem>> itemsByOrder =
                OrderItemRepository.findByOrderIds(
                        connection,
                        tenantId,
                        orderIds
                );

        // Verify grouping
        if (itemsByOrder.size() != orders.size()) {

            throw new AssertionError(
                    "Unexpected number of order groups"
            );
        }

        BigDecimal tenantTotal = BigDecimal.ZERO;

        int verifiedOrders = 0;

        int verifiedItems = 0;

        // Validate individual orders
        for (Order order : orders) {

            OrderKey key = new OrderKey(
                    order.tenantId(),
                    order.orderId()
            );

            List<OrderItem> items =
                    itemsByOrder.get(key);

            if (items == null) {

                throw new AssertionError(
                        "Missing order item group: "
                        + order.orderId()
                );
            }

            BigDecimal calculatedTotal;

            try {

                calculatedTotal =
                        OrderBalanceValidator.validate(
                                order,
                                items
                        );

            } catch (IllegalArgumentException e) {

                throw new AssertionError(
                        "Balance validation failed for "
                        + order.orderId()
                        + ": "
                        + e.getMessage(),
                        e
                );
            }

            BigDecimal storedTotal =
                    BigDecimal.valueOf(
                            order.totalPaise(),
                            2
                    );

            tenantTotal = tenantTotal.add(
                    calculatedTotal
            );

            verifiedOrders++;

            verifiedItems += items.size();

            System.out.println(
                    "Order ID: " + order.orderId()
            );

            System.out.println(
                    "Order status: " + order.status()
            );

            System.out.println(
                    "Total items: " + items.size()
            );

            System.out.println(
                    "Stored amount: INR "
                    + storedTotal
            );

            System.out.println(
                    "Calculated amount: INR "
                    + calculatedTotal
            );

            System.out.println(
                    "Balance validation PASSED"
            );

            System.out.println("-".repeat(60));
        }

        // Verify item count
        if (verifiedItems != expectedItemCount) {

            throw new AssertionError(
                    "Unexpected item count for "
                    + tenantCode
            );
        }

        // Verify tenant amount
        if (tenantTotal.compareTo(
                new BigDecimal(expectedAmount)) != 0) {

            throw new AssertionError(
                    "Unexpected tenant amount for "
                    + tenantCode
            );
        }

        System.out.println(
                "Verified orders: " + verifiedOrders
        );

        System.out.println(
                "Verified items: " + verifiedItems
        );

        System.out.println(
                "Tenant amount: INR " + tenantTotal
        );

        return tenantTotal;
    }
}