package com.tenantsplice.core;
import com.tenantsplice.domain.RecoveryModel.Order;

public final class OrderPolicy {

    private OrderPolicy(){

    }
     public static void validateForInsert(Order order) {

        if (order == null) {
            throw new IllegalArgumentException(
                    "Order cannot be null");
        }

        if (order.tenantId() == null) {
            throw new IllegalArgumentException(
                    "Tenant ID cannot be null");
        }

        if (order.orderId() == null) {
            throw new IllegalArgumentException(
                    "Order ID cannot be null");
        }

        if (order.status() == null
                || order.status().isBlank()) {

            throw new IllegalArgumentException(
                    "Order status cannot be empty");
        }

        if (!"PAID".equals(order.status())) {

            throw new IllegalArgumentException(
                    "Only PAID orders are eligible for recovery");
        }

        if (order.totalPaise() < 0) {

            throw new IllegalArgumentException(
                    "Order amount cannot be negative");
        }
    }
}