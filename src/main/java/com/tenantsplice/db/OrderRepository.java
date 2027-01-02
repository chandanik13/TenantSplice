package com.tenantsplice.db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.tenantsplice.domain.RecoveryModel.Order;

public final class OrderRepository {

    // Prevent unnecessary object creation
    private OrderRepository() {
    }


    // ==================================================
    // RECORD - ORDER WITH HUMAN-READABLE CODE
    // ==================================================

    public record CodedOrder(
            Order order,
            String orderCode
    ) {
    }


    // ==================================================
    // METHOD 1 - VALIDATE TENANT CODE
    // ==================================================

    private static void validateTenantCode(
            String tenantCode) {

        if (tenantCode == null || tenantCode.isBlank()) {

            throw new IllegalArgumentException(
                    "Tenant code cannot be null or blank"
            );
        }
    }


    // ==================================================
    // METHOD 2 - AUTOMATIC CONNECTION MANAGEMENT
    // ==================================================

    public static List<Order> findByTenantCode(
            String tenantCode) throws SQLException {

        // Validate before opening database connection
        validateTenantCode(tenantCode);

        // Create and automatically close connection
        try (Connection connection =
                     DatabaseConnection.getConnection()) {

            return queryOrdersByTenantCode(
                    connection,
                    tenantCode
            );
        }
    }


    // ==================================================
    // METHOD 3 - REUSE EXISTING DATABASE CONNECTION
    // ==================================================

    public static List<Order> findByTenantCode(
            Connection connection,
            String tenantCode) throws SQLException {

        // Validate database connection
        if (connection == null) {

            throw new IllegalArgumentException(
                    "Database connection is required"
            );
        }

        // Validate tenant code
        validateTenantCode(tenantCode);

        // Reuse caller-provided connection
        return queryOrdersByTenantCode(
                connection,
                tenantCode
        );
    }


    // ==================================================
    // METHOD 4 - COMMON ORDER RETRIEVAL LOGIC
    // ==================================================

    private static List<Order> queryOrdersByTenantCode(
            Connection connection,
            String tenantCode) throws SQLException {

        // Create list to store retrieved orders
        List<Order> orders = new ArrayList<>();

        // Retrieve orders belonging to selected tenant
        String sql = """
                SELECT
                    o.tenant_id,
                    o.order_id,
                    o.status,
                    o.total_paise
                FROM public.orders o
                INNER JOIN public.tenants t
                    ON o.tenant_id = t.tenant_id
                WHERE t.tenant_code = ?
                ORDER BY o.order_code
                """;

        // Prepare SQL statement
        try (PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            // Bind tenant code
            statement.setString(1, tenantCode);

            // Execute query
            try (ResultSet result =
                         statement.executeQuery()) {

                // Process each database row
                while (result.next()) {

                    UUID tenantId = result.getObject(
                            "tenant_id",
                            UUID.class
                    );

                    UUID orderId = result.getObject(
                            "order_id",
                            UUID.class
                    );

                    String status = result.getString(
                            "status"
                    );

                    long totalPaise = result.getLong(
                            "total_paise"
                    );

                    // Convert database row into Order
                    Order order = new Order(
                            tenantId,
                            orderId,
                            status,
                            totalPaise
                    );

                    // Add order to collection
                    orders.add(order);
                }
            }
        }

        // Return retrieved orders
        return orders;
    }


    // ==================================================
    // METHOD 5 - RETRIEVE CODED ORDERS USING TENANT UUID
    // ==================================================

    public static Optional<List<CodedOrder>> findByTenantId(
            UUID tenantId) throws SQLException {

        // Validate tenant identity
        if (tenantId == null) {

            throw new IllegalArgumentException(
                    "Tenant ID cannot be null"
            );
        }

        List<CodedOrder> orders = new ArrayList<>();

        // Retrieve tenant and associated orders
        String sql = """
                SELECT
                    t.tenant_id,
                    o.order_id,
                    o.order_code,
                    o.status,
                    o.total_paise
                FROM public.tenants t
                LEFT JOIN public.orders o
                    ON t.tenant_id = o.tenant_id
                WHERE t.tenant_id = ?
                ORDER BY o.order_code
                """;

        try (Connection connection =
                     DatabaseConnection.getConnection();

             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            // Bind tenant UUID
            statement.setObject(1, tenantId);

            // Execute SQL query
            try (ResultSet result =
                         statement.executeQuery()) {

                // Tenant does not exist
                if (!result.next()) {

                    return Optional.empty();
                }

                do {

                    UUID orderId = result.getObject(
                            "order_id",
                            UUID.class
                    );

                    // Existing tenant without orders
                    if (orderId == null) {

                        continue;
                    }

                    // Create Order object
                    Order order = new Order(

                            result.getObject(
                                    "tenant_id",
                                    UUID.class
                            ),

                            orderId,

                            result.getString("status"),

                            result.getLong("total_paise")
                    );

                    // Retrieve human-readable order code
                    String orderCode =
                            result.getString("order_code");

                    // Create coded order
                    orders.add(
                            new CodedOrder(
                                    order,
                                    orderCode
                            )
                    );

                } while (result.next());
            }
        }

        // Return unmodifiable order list
        return Optional.of(List.copyOf(orders));
    }

}