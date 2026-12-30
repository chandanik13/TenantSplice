package com.tenantsplice.domain;

import java.util.Objects;
import java.util.UUID;

public record Tenant(
        UUID tenantId,
        String tenantName
) {

    public Tenant {

        Objects.requireNonNull(
                tenantId,
                "Tenant ID cannot be null"
        );

        Objects.requireNonNull(
                tenantName,
                "Tenant name cannot be null"
        );

        tenantName = tenantName.strip();

        if (tenantName.isBlank()) {

            throw new IllegalArgumentException(
                    "Tenant name cannot be empty"
            );
        }
    }
}