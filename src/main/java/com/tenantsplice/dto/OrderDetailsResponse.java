package com.tenantsplice.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import com.tenantsplice.core.OrderBalanceValidator;
import com.tenantsplice.domain.CodedItem;
import com.tenantsplice.domain.RecoveryModel.Order;

public record OrderDetailsResponse(

        UUID tenantId,

        UUID orderId,

        String orderCode,

        String status,

        String orderAmount,

        String calculatedAmount,

        String difference,

        BalanceStatus balanceStatus,

        List<OrderItemResponse> items

) {

    public enum BalanceStatus {

        VERIFIED,

        MISMATCH,

        NO_ITEMS
    }


    // Protect the response list from modification

    public OrderDetailsResponse {

        items = List.copyOf(items);
    }


    public static OrderDetailsResponse from(

            Order order,

            String orderCode,

            List<CodedItem> rows

    ) {

        // Convert original amount into rupees

        BigDecimal expected =
                BigDecimal.valueOf(
                        order.totalPaise(),
                        2
                );

        BigDecimal total;

        BalanceStatus balance;


        // Handle orders without products

        if (rows.isEmpty()) {

            total = BigDecimal.ZERO.setScale(2);

            balance = BalanceStatus.NO_ITEMS;

        } else {

            // Extract OrderItem objects

            total = OrderBalanceValidator
                    .calculateTotal(

                            order,

                            rows.stream()
                                    .map(CodedItem::item)
                                    .toList()
                    );


            // Compare calculated amount

            balance = total.compareTo(expected) == 0

                    ? BalanceStatus.VERIFIED

                    : BalanceStatus.MISMATCH;
        }


        // Create final response

        return new OrderDetailsResponse(

                order.tenantId(),

                order.orderId(),

                orderCode,

                order.status(),

                expected.toPlainString(),

                total.toPlainString(),

                expected.subtract(total)
                        .toPlainString(),

                balance,

                rows.stream()
                        .map(OrderItemResponse::from)
                        .toList()
        );
    }
}