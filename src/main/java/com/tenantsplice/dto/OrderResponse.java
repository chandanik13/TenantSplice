package com.tenantsplice.dto;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.UUID;

import com.tenantsplice.domain.RecoveryModel.Order;

public record OrderResponse(

        UUID tenantId,
        UUID orderId,
        String orderCode,
        String status,
        String amount

) {

    public OrderResponse {

        Objects.requireNonNull(tenantId);
        Objects.requireNonNull(orderId);
        Objects.requireNonNull(orderCode);
        Objects.requireNonNull(status);
        Objects.requireNonNull(amount);

        if (orderCode.isBlank()) {

            throw new IllegalArgumentException(
                    "Order code cannot be blank"
            );
        }
    }

    public static OrderResponse from(
            Order order,
            String orderCode
    ) {

        Objects.requireNonNull(
                order,
                "Order cannot be null"
        );

        BigDecimal amountInRupees =
                BigDecimal.valueOf(
                        order.totalPaise(),
                        2
                );

        return new OrderResponse(
                order.tenantId(),
                order.orderId(),
                orderCode,
                order.status(),
                amountInRupees.toPlainString()
        );
    }
}