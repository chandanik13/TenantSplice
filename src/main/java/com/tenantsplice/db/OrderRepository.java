package com.tenantsplice.db;
import java.util.Optional;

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
    public record CodedOrder(
        Order order,
        String orderCode
) {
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
    public static Optional<List<CodedOrder>> findByTenantId(
        UUID tenantId
) throws SQLException {

    if (tenantId == null) {

        throw new IllegalArgumentException(
                "Tenant ID cannot be null"
        );
    }

    List<CodedOrder> orders = new ArrayList<>();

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

    try (
            Connection connection =
                    DatabaseConnection.getConnection();

            PreparedStatement statement =
                    connection.prepareStatement(sql)
    ) {

        statement.setObject(1, tenantId);

        try (ResultSet result =
                     statement.executeQuery()) {

            if (!result.next()) {

                return Optional.empty();
            }

            do {

                UUID orderId = result.getObject(
                        "order_id",
                        UUID.class
                );

                if (orderId == null) {
                    continue;
                }

                Order order = new Order(

                        result.getObject(
                                "tenant_id",
                                UUID.class
                        ),

                        orderId,

                        result.getString("status"),

                        result.getLong("total_paise")
                );

                String orderCode =
                        result.getString("order_code");

                orders.add(
                        new CodedOrder(order, orderCode)
                );

            } while (result.next());
        }
    }

    return Optional.of(List.copyOf(orders));
}
}