package com.tenantsplice;

import java.util.List;
import java.util.UUID;

import com.tenantsplice.domain.CodedItem;
import com.tenantsplice.domain.OrderItem;
import com.tenantsplice.domain.OrderKey;
import com.tenantsplice.domain.RecoveryModel.Order;
import com.tenantsplice.dto.OrderDetailsResponse;
import com.tenantsplice.dto.OrderDetailsResponse.BalanceStatus;

public class OrderDetailsChecks {

    public static void main(String[] args) {

        // Create test order key

        OrderKey key = new OrderKey(
                UUID.randomUUID(),
                UUID.randomUUID()
        );


        // Create an order worth Rs. 1200

        Order order = new Order(
                key.tenantId(),
                key.orderId(),
                "PAID",
                120000
        );


        // Product 1 - Keyboard

        CodedItem keyboard = new CodedItem(

                new OrderItem(
                        key,
                        UUID.randomUUID(),
                        1,
                        50000
                ),

                "ITM001",

                "KEYBOARD"
        );


        // Product 2 - Mouse

        CodedItem mouse = new CodedItem(

                new OrderItem(
                        key,
                        UUID.randomUUID(),
                        1,
                        30000
                ),

                "ITM002",

                "MOUSE"
        );


        // Product 3 - USB Hub

        CodedItem hub = new CodedItem(

                new OrderItem(
                        key,
                        UUID.randomUUID(),
                        1,
                        40000
                ),

                "ITM003",

                "USB-HUB"
        );


        // Test 1 - Correct balance

        check(

                order,

                List.of(keyboard, mouse, hub),

                BalanceStatus.VERIFIED,

                "0.00"
        );


        // Test 2 - Missing USB Hub

        check(

                order,

                List.of(keyboard, mouse),

                BalanceStatus.MISMATCH,

                "400.00"
        );


        // Test 3 - No products

        check(

                order,

                List.of(),

                BalanceStatus.NO_ITEMS,

                "1200.00"
        );


        System.out.println(
                "All order details checks passed."
        );
    }


    private static void check(

            Order order,

            List<CodedItem> rows,

            BalanceStatus expected,

            String difference

    ) {

        OrderDetailsResponse result =
                OrderDetailsResponse.from(

                        order,

                        "ORD101",

                        rows
                );

        if (result.balanceStatus() != expected ||

                !result.difference()
                        .equals(difference)) {

            throw new AssertionError(result);
        }

        System.out.println(

                expected +

                " PASSED, difference = " +

                difference
        );
    }
}