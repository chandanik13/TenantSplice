package com.tenantsplice.domain;

import java.util.UUID;
import java.util.Objects;

public record OrderKey(
        UUID tenantId,
        UUID orderId) {

    public OrderKey {

        Objects.requireNonNull(
                tenantId,
                "Tenant ID cannot be null");

        Objects.requireNonNull(
                orderId,
                "Order ID cannot be null");
    }
}