package com.tenantsplice.core;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

import com.tenantsplice.domain.OrderItem;
import com.tenantsplice.domain.OrderKey;
import com.tenantsplice.domain.RecoveryModel;
import com.tenantsplice.domain.RecoveryModel.Order;

public final class OrderPlanner {

    private OrderPlanner() {
    }

    // Recovery actions

    public enum Action {
        INSERT,
        SKIP,
        CONFLICT,
        ABSENT
    }

    // 1. Single order comparison

    public static Action compareOrder(
            String backupOrder,
            String liveOrder) {

        if (backupOrder == null) {
            return Action.ABSENT;
        }

        if (liveOrder == null) {
            return Action.INSERT;
        }

        return backupOrder.equals(liveOrder)
                ? Action.SKIP
                : Action.CONFLICT;
    }

    // 2. Multiple order comparison

    public static Map<Integer, Action> compareOrders(
            Map<Integer, String> backupOrders,
            Map<Integer, String> liveOrders,
            List<Integer> requestedIds) {

        Map<Integer, Action> result = new LinkedHashMap<>();

        Set<Integer> visited = new HashSet<>();

        for (Integer id : requestedIds) {

            validateId(id, visited);

            String old = readValue(backupOrders, id);

            String current = readValue(liveOrders, id);

            result.put(id, compareOrder(old, current));
        }

        return result;
    }

    // 3. Tenant-specific order comparison

    public static Map<OrderKey, Action> compareTenantOrders(
            UUID tenantId,
            Map<OrderKey, String> backupOrders,
            Map<OrderKey, String> liveOrders,
            List<UUID> requestedIds) {

        Objects.requireNonNull(
                tenantId, "Tenant ID cannot be null");

        Map<OrderKey, Action> result = new LinkedHashMap<>();

        Set<UUID> visited = new HashSet<>();

        for (UUID id : requestedIds) {

            validateId(id, visited);

            OrderKey key = new OrderKey(tenantId, id);

            String old = readValue(backupOrders, key);

            String current = readValue(liveOrders, key);

            result.put(key, compareOrder(old, current));
        }

        return result;
    }

    // 4. Complete recovery planning using shared model

    public static List<RecoveryModel.Step> plan(
        RecoveryModel.Scope scope,
        Map<OrderKey, Order> backup,
        Map<OrderKey, Order> live,
        Map<OrderKey, List<OrderItem>> backupItems,
        Map<OrderKey, List<OrderItem>> liveItems) {

    List<RecoveryModel.Step> steps =
            new ArrayList<>();

    Set<UUID> visited = new HashSet<>();

    for (UUID id : scope.orderIds()) {

        validateId(id, visited);

        OrderKey key = new OrderKey(
                scope.tenantId(),
                id
        );

        Order old = readOrder(backup, key);

        Order current = readOrder(live, key);

        RecoveryModel.Action action;

        if (old == null) {

            action = RecoveryModel.Action.ABSENT;

        } else if (current == null) {

            OrderPolicy.validateForInsert(old);

            OrderBalanceValidator.validate(
                    old,
                    backupItems.getOrDefault(
                            key,
                            List.of()
                    )
            );

            action = RecoveryModel.Action.INSERT;

        } else if (old.equals(current)) {

            action = compareItems(
                    old,
                    backupItems.get(key),
                    liveItems.get(key)
            );

        } else {

            action = RecoveryModel.Action.CONFLICT;
        }

        steps.add(
                new RecoveryModel.Step(
                        id,
                        action
                )
        );
    }

    return List.copyOf(steps);
}
    // 5. Read and validate complete order

    private static Order readOrder(
            Map<OrderKey, Order> orders,
            OrderKey key) {

        Order order = readValue(orders, key);

        if (order == null) {
            return null;
        }

        if (!key.tenantId().equals(order.tenantId())
                || !key.orderId().equals(order.orderId())) {

            throw new IllegalArgumentException(
                    "Order does not match its key");
        }

        return order;
    }

    // 6. Validate order ID and detect duplicates

    private static <T> void validateId(
            T id,
            Set<T> visited) {

        if (id == null) {

            throw new IllegalArgumentException(
                    "Order ID cannot be null");
        }

        if (!visited.add(id)) {

            throw new IllegalArgumentException(
                    "Duplicate order ID: " + id);
        }
    }

    // 7. Read values safely from a map

    private static <K, V> V readValue(
            Map<K, V> orders,
            K key) {

        if (!orders.containsKey(key)) {
            return null;
        }

        V value = orders.get(key);

        if (value == null) {

            throw new IllegalArgumentException(
                    "Invalid order value: " + key);
        }

        return value;
    }
    private static RecoveryModel.Action compareItems(
        Order order,
        List<OrderItem> backup,
        List<OrderItem> live) {

    // Reject missing item data
    if (backup == null || live == null) {

        throw new IllegalArgumentException(
                "Item data not loaded"
        );
    }

    // Verify backup financial consistency
    OrderBalanceValidator.validate(
            order,
            backup
    );

    // Detect missing or additional items
    if (backup.size() != live.size()) {

        return RecoveryModel.Action.CONFLICT;
    }

    // Compare complete item records
    if (!new HashSet<>(backup).equals(
            new HashSet<>(live))) {

        return RecoveryModel.Action.CONFLICT;
    }

    // Order and associated items match
    return RecoveryModel.Action.SKIP;
}
}