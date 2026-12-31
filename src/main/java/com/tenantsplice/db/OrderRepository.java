package com.tenantsplice.db;

import com.tenantsplice.domain.RecoveryModel.Order;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class OrderRepository {

    private OrderRepository() {
    }

    public static List<Order> findByTenantCode(
            String tenantCode) throws SQLException {

        // Validate tenant code
        if (tenantCode == null || tenantCode.isBlank()) {

            throw new IllegalArgumentException(
                    "Tenant code cannot be null or blank"
            );
        }

        // Create an empty list to store orders
        List<Order> orders = new ArrayList<>();

        // SQL query to fetch tenant-specific orders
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

        // Establish database connection
        try (Connection connection =
                     DatabaseConnection.getConnection();

             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            // Bind tenant code to SQL query
            statement.setString(1, tenantCode);

            // Execute SQL query
            try (ResultSet result = statement.executeQuery()) {

                // Process each returned row
                while (result.next()) {

                    UUID tenantId = result.getObject(
                            "tenant_id", UUID.class
                    );

                    UUID orderId = result.getObject(
                            "order_id", UUID.class
                    );

                    String status = result.getString(
                            "status"
                    );

                    long totalPaise = result.getLong(
                            "total_paise"
                    );

                    // Convert database row into Java object
                    Order order = new Order(
                            tenantId,
                            orderId,
                            status,
                            totalPaise
                    );

                    // Add order to the list
                    orders.add(order);
                }
            }
        }

        // Return all retrieved orders
        return orders;
    }
}