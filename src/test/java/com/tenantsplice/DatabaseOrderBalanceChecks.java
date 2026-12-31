package com.tenantsplice;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;

import com.tenantsplice.core.OrderBalanceValidator;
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
                "TenantSplice Database Order Balance Checks"
        );

        System.out.println("=".repeat(60));

        // Validate first tenant
        BigDecimal firstTenantTotal =
                validateTenantOrders("TNT001", 4);

        // Validate second tenant
        BigDecimal secondTenantTotal =
                validateTenantOrders("TNT002", 1);

        // Calculate combined amount
        BigDecimal grandTotal =
                firstTenantTotal.add(secondTenantTotal);

        System.out.println();
        System.out.println("=".repeat(60));

        System.out.println(
                "TNT001 Total: INR " + firstTenantTotal
        );

        System.out.println(
                "TNT002 Total: INR " + secondTenantTotal
        );

        System.out.println(
                "Grand Total: INR " + grandTotal
        );

        System.out.println(
                "All database order balance checks passed."
        );

        System.out.println("=".repeat(60));
    }

    private static BigDecimal validateTenantOrders(
            String tenantCode,
            int expectedOrderCount)
            throws SQLException {

        System.out.println();

        System.out.println(
                "Validating tenant: " + tenantCode
        );

        System.out.println("-".repeat(60));

        // Retrieve orders from database
        List<Order> orders =
                OrderRepository.findByTenantCode(
                        tenantCode
                );

        // Verify expected sample order count
        if (orders.size() != expectedOrderCount) {

            throw new AssertionError(
                    "Unexpected order count for "
                    + tenantCode
                    + ". Expected " + expectedOrderCount
                    + " but found " + orders.size()
            );
        }

        // Initialize tenant total
        BigDecimal tenantTotal = BigDecimal.ZERO;

        int verifiedOrders = 0;
        int verifiedItems = 0;

        // Process individual orders
        for (Order order : orders) {

            // Create composite order identity
            OrderKey key = new OrderKey(
                    order.tenantId(),
                    order.orderId()
            );

            // Retrieve associated items
            List<OrderItem> items =
                    OrderItemRepository.findByOrderKey(
                            key
                    );

            BigDecimal calculatedTotal;

            try {

                // Reuse existing business validator
                calculatedTotal =
                        OrderBalanceValidator.validate(
                                order,
                                items
                        );

            } catch (IllegalArgumentException e) {

                throw new AssertionError(
                        "Validation failed for tenant "
                        + tenantCode
                        + ", order " + order.orderId()
                        + ": " + e.getMessage(),
                        e
                );
            }

            // Convert database amount into rupees
            BigDecimal storedTotal =
                    BigDecimal.valueOf(
                            order.totalPaise(), 2
                    );

            // Update tenant summary
            tenantTotal = tenantTotal.add(
                    calculatedTotal
            );

            verifiedOrders++;

            verifiedItems += items.size();

            // Display validation result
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
                    "Stored amount: INR " + storedTotal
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