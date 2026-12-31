package com.tenantsplice.db;

import com.tenantsplice.domain.OrderItem;
import com.tenantsplice.domain.OrderKey;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class OrderItemRepository {

    private OrderItemRepository() {
    }

    public static List<OrderItem> findByOrderKey(
            OrderKey key) throws SQLException {

        // Validate order key
        if (key == null) {

            throw new IllegalArgumentException(
                    "Order key cannot be null"
            );
        }

        // Validate tenant and order IDs
        if (key.tenantId() == null ||
                key.orderId() == null) {

            throw new IllegalArgumentException(
                    "Tenant ID and Order ID are required"
            );
        }

        // Create list to store order items
        List<OrderItem> items = new ArrayList<>();

        // Fetch items belonging to a specific tenant and order
        String sql = """
                SELECT
                    tenant_id,
                    order_id,
                    item_id,
                    quantity,
                    price_paise
                FROM public.order_items
                WHERE tenant_id = ?
                  AND order_id = ?
                ORDER BY item_id
                """;

        // Establish database connection
        try (Connection connection =
                     DatabaseConnection.getConnection();

             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            // Bind composite key parameters
            statement.setObject(1, key.tenantId());
            statement.setObject(2, key.orderId());

            // Execute SQL query
            try (ResultSet result = statement.executeQuery()) {

                // Process each database row
                while (result.next()) {

                    UUID tenantId = result.getObject(
                            "tenant_id", UUID.class
                    );

                    UUID orderId = result.getObject(
                            "order_id", UUID.class
                    );

                    UUID itemId = result.getObject(
                            "item_id", UUID.class
                    );

                    int quantity = result.getInt(
                            "quantity"
                    );

                    long unitPricePaise = result.getLong(
                            "price_paise"
                    );

                    // Create order key from retrieved data
                    OrderKey retrievedKey = new OrderKey(
                            tenantId,
                            orderId
                    );

                    // Verify tenant and order ownership
                    if (!key.equals(retrievedKey)) {

                        throw new IllegalStateException(
                                "Order item ownership mismatch"
                        );
                    }

                    // Convert database row into OrderItem
                    OrderItem item = new OrderItem(
                            retrievedKey,
                            itemId,
                            quantity,
                            unitPricePaise
                    );

                    // Add item to list
                    items.add(item);
                }
            }
        }

        // Return retrieved items
        return items;
    }
}