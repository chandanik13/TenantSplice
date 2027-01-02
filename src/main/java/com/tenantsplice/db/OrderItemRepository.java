package com.tenantsplice.db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.tenantsplice.domain.CodedItem;
import com.tenantsplice.domain.OrderItem;
import com.tenantsplice.domain.OrderKey;
import com.tenantsplice.domain.RecoveryModel.Order;
import java.util.Map;
import java.util.HashMap;
import java.util.Collections;
import java.util.Objects;

public final class OrderItemRepository {


    // Private constructor

    private OrderItemRepository() {
    }


    // ==========================================
    // RECORD - ORDER WITH ITEMS
    // ==========================================

    public record OrderWithItems(

            Order order,

            String orderCode,

            List<CodedItem> items

    ) {

        public OrderWithItems {

            items = List.copyOf(items);
        }
    }


    // ==========================================
    // METHOD 1 - RETRIEVE ORDER ITEMS
    // ==========================================

    public static List<OrderItem> findByOrderKey(

            OrderKey key

    ) throws SQLException {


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


        // Create empty collection

        List<OrderItem> items = new ArrayList<>();


        // Retrieve tenant-specific order items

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

        try (

                Connection connection =
                        DatabaseConnection.getConnection();

                PreparedStatement statement =
                        connection.prepareStatement(sql)

        ) {

            // Bind query parameters

            statement.setObject(
                    1,
                    key.tenantId()
            );

            statement.setObject(
                    2,
                    key.orderId()
            );


            // Execute SQL query

            try (

                    ResultSet result =
                            statement.executeQuery()

            ) {

                while (result.next()) {


                    // Create order key

                    OrderKey retrievedKey =
                            new OrderKey(

                                    result.getObject(
                                            "tenant_id",
                                            UUID.class
                                    ),

                                    result.getObject(
                                            "order_id",
                                            UUID.class
                                    )
                            );


                    // Verify ownership

                    if (!key.equals(retrievedKey)) {

                        throw new IllegalStateException(
                                "Order item ownership mismatch"
                        );
                    }


                    // Create OrderItem object

                    OrderItem item = new OrderItem(

                            retrievedKey,

                            result.getObject(
                                    "item_id",
                                    UUID.class
                            ),

                            result.getInt("quantity"),

                            result.getLong("price_paise")
                    );


                    // Add product to collection

                    items.add(item);
                }
            }
        }


        // Return retrieved products

        return items;

    } // END OF METHOD 1



    // ==========================================
    // METHOD 2 - RETRIEVE COMPLETE ORDER DETAILS
    // ==========================================

    public static Optional<OrderWithItems>
            findDetailsByOrderKey(

                    OrderKey key

            ) throws SQLException {


        // Validate input

        if (key == null) {

            throw new IllegalArgumentException(
                    "Order key cannot be null"
            );
        }


        // Retrieve order and product information

        String sql = """
                SELECT

                    o.tenant_id,
                    o.order_id,
                    o.order_code,
                    o.status,
                    o.total_paise,

                    i.item_id,
                    i.item_code,
                    i.sku,
                    i.quantity,
                    i.price_paise

                FROM public.orders o

                LEFT JOIN public.order_items i

                    ON i.tenant_id = o.tenant_id

                    AND i.order_id = o.order_id

                WHERE o.tenant_id = ?

                  AND o.order_id = ?

                ORDER BY i.item_code, i.item_id
                """;


        // Establish database connection

        try (

                Connection connection =
                        DatabaseConnection.getConnection();

                PreparedStatement statement =
                        connection.prepareStatement(sql)

        ) {


            // Bind tenant ID and order ID

            statement.setObject(
                    1,
                    key.tenantId()
            );

            statement.setObject(
                    2,
                    key.orderId()
            );


            // Execute SQL query

            try (

                    ResultSet result =
                            statement.executeQuery()

            ) {


                // Check whether order exists

                if (!result.next()) {

                    return Optional.empty();
                }


                // Retrieve order identification

                OrderKey retrievedKey =
                        new OrderKey(

                                result.getObject(
                                        "tenant_id",
                                        UUID.class
                                ),

                                result.getObject(
                                        "order_id",
                                        UUID.class
                                )
                        );


                // Verify order ownership

                if (!key.equals(retrievedKey)) {

                    throw new IllegalStateException(
                            "Order ownership mismatch"
                    );
                }


                // Create original order object

                Order order = new Order(

                        retrievedKey.tenantId(),

                        retrievedKey.orderId(),

                        result.getString("status"),

                        result.getLong("total_paise")
                );


                // Retrieve human-readable order code

                String orderCode =
                        result.getString("order_code");


                // Create product collection

                List<CodedItem> items =
                        new ArrayList<>();


                // Process all product records

                do {

                    UUID itemId = result.getObject(

                            "item_id",

                            UUID.class
                    );


                    // Handle existing order without items

                    if (itemId == null) {

                        continue;
                    }


                    // Create OrderItem object

                    OrderItem item = new OrderItem(

                            retrievedKey,

                            itemId,

                            result.getInt("quantity"),

                            result.getLong("price_paise")
                    );


                    // Create CodedItem object

                    CodedItem codedItem = new CodedItem(

                            item,

                            result.getString("item_code"),

                            result.getString("sku")
                    );


                    // Add product to collection

                    items.add(codedItem);

                } while (result.next());


                // Return complete order information

                return Optional.of(

                        new OrderWithItems(

                                order,

                                orderCode,

                                items
                        )
                );
            }
        }

    } // END OF METHOD 2
    // Retrieve items for multiple orders of one tenant
public static Map<OrderKey, List<OrderItem>>
findByOrderIds(
        Connection connection,
        UUID tenantId,
        List<UUID> orderIds) throws SQLException {

    // Validate input
    Objects.requireNonNull(
            connection,
            "Database connection is required"
    );

    Objects.requireNonNull(
            tenantId,
            "Tenant ID is required"
    );

    Objects.requireNonNull(
            orderIds,
            "Order IDs are required"
    );

    // Reject null IDs and remove duplicates
    List<UUID> ids = List.copyOf(orderIds)
            .stream()
            .distinct()
            .toList();

    // Handle empty input
    if (ids.isEmpty()) {

        return Map.of();
    }

    // Limit batch size
    if (ids.size() > 100) {

        throw new IllegalArgumentException(
                "Maximum 100 orders per batch"
        );
    }

    // Initialize HashMap
    Map<OrderKey, List<OrderItem>> groups =
            new HashMap<>();

    // Create an empty group for every requested order
    for (UUID orderId : ids) {

        OrderKey key = new OrderKey(
                tenantId,
                orderId
        );

        groups.put(
                key,
                new ArrayList<>()
        );
    }

    // Generate SQL parameter placeholders
    String placeholders = String.join(
            ", ",
            Collections.nCopies(ids.size(), "?")
    );

    // Retrieve all matching items in one query
    String sql = """
            SELECT
                tenant_id,
                order_id,
                item_id,
                quantity,
                price_paise
            FROM public.order_items
            WHERE tenant_id = ?
              AND order_id IN (%s)
            ORDER BY order_id, item_id
            """.formatted(placeholders);

    // Prepare SQL statement
    try (PreparedStatement statement =
                 connection.prepareStatement(sql)) {

        // Bind tenant ID
        statement.setObject(1, tenantId);

        // Bind order IDs
        for (int i = 0; i < ids.size(); i++) {

            statement.setObject(
                    i + 2,
                    ids.get(i)
            );
        }

        // Execute batch retrieval
        try (ResultSet result =
                     statement.executeQuery()) {

            while (result.next()) {

                // Read database values
                UUID retrievedTenantId =
                        result.getObject(
                                "tenant_id",
                                UUID.class
                        );

                UUID retrievedOrderId =
                        result.getObject(
                                "order_id",
                                UUID.class
                        );

                UUID itemId =
                        result.getObject(
                                "item_id",
                                UUID.class
                        );

                int quantity =
                        result.getInt("quantity");

                long unitPricePaise =
                        result.getLong("price_paise");

                // Create composite order key
                OrderKey key = new OrderKey(
                        retrievedTenantId,
                        retrievedOrderId
                );

                // Retrieve the corresponding item group
                List<OrderItem> group = groups.get(key);

                // Reject unexpected tenant or order
                if (group == null) {

                    throw new IllegalStateException(
                            "Unexpected tenant or order"
                    );
                }

                // Create OrderItem object
                OrderItem item = new OrderItem(
                        key,
                        itemId,
                        quantity,
                        unitPricePaise
                );

                // Add item to its respective order
                group.add(item);
            }
        }
    }

    return groups;
}


} // END OF CLASS