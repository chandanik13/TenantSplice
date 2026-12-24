package com.tenantsplice.core;

import java.util.UUID;
import java.util.Objects;

import com.tenantsplice.domain.OrderKey;

import java.util.Map;
import java.util.List;
import java.util.HashSet;
import java.util.Set;
import java.util.LinkedHashMap;

public final class OrderPlanner {

    private OrderPlanner() {
    }

    public enum Action {
        INSERT,
        SKIP,
        CONFLICT,
        ABSENT
    }

    // Compare a single order
    public static Action compareOrder(
            String backupOrder,
            String liveOrder) {

        if (backupOrder == null) {
            return Action.ABSENT;
        }

        if (liveOrder == null) {
            return Action.INSERT;
        }

        if (backupOrder.equals(liveOrder)) {
            return Action.SKIP;
        }

        return Action.CONFLICT;
    }

    // Compare multiple orders
    public static Map<Integer, Action> compareOrders(
            Map<Integer, String> backupOrders,
            Map<Integer, String> liveOrders,
            List<Integer> requestedIds) {

        Map<Integer, Action> result = new LinkedHashMap<>();

        Set<Integer> visited = new HashSet<>();

        for (int i = 0; i < requestedIds.size(); i++) {

            Integer orderId = requestedIds.get(i);

            // Check null order ID
            if (orderId == null) {
                throw new IllegalArgumentException(
                        "Order ID cannot be null");
            }

            // Check duplicate order ID
            if (!visited.add(orderId)) {
                throw new IllegalArgumentException(
                        "Duplicate order ID: " + orderId);
            }

            // Get order details
            String backupOrder = backupOrders.get(orderId);

            String liveOrder = liveOrders.get(orderId);

            // Check invalid order values
            if ((backupOrders.containsKey(orderId)
                    && backupOrder == null)
                    || (liveOrders.containsKey(orderId)
                    && liveOrder == null)) {

                throw new IllegalArgumentException(
                        "Invalid order value: " + orderId);
            }

            // Compare individual order
            Action action = compareOrder(backupOrder, liveOrder);

            // Store final decision
            result.put(orderId, action);
        }
        public static Map<OrderKey, Action> compareTenantOrders(
        UUID tenantId,
        Map<OrderKey, String> backupOrders,
        Map<OrderKey, String> liveOrders,
        List<UUID> requestedIds) {

    Objects.requireNonNull(tenantId, "Tenant ID cannot be null");

    Map<OrderKey, Action> result = new LinkedHashMap<>();

    Set<UUID> visited = new HashSet<>();

    for (int i = 0; i < requestedIds.size(); i++) {

        UUID orderId = requestedIds.get(i);

        if (orderId == null) {
            throw new IllegalArgumentException(
                    "Order ID cannot be null");
        }

        if (!visited.add(orderId)) {
            throw new IllegalArgumentException(
                    "Duplicate order ID: " + orderId);
        }

        OrderKey key = new OrderKey(tenantId, orderId);

        String backupOrder = backupOrders.get(key);

        String liveOrder = liveOrders.get(key);

        if ((backupOrders.containsKey(key)
                && backupOrder == null)
                || (liveOrders.containsKey(key)
                && liveOrder == null)) {

            throw new IllegalArgumentException(
                    "Invalid order value");
        }

        Action action = compareOrder(
                backupOrder, liveOrder);

        result.put(key, action);
    }


        return result;
    }
}