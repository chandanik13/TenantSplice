package com.tenantsplice.domain;

import java.util.Objects;
import java.util.UUID;

public record Tenant(

        UUID tenantId,

        String tenantName,

        String tenantCode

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

        Objects.requireNonNull(
                tenantCode,
                "Tenant code cannot be null"
        );

        tenantName = tenantName.strip();

        tenantCode = tenantCode.strip();

        if (tenantName.isBlank()) {

            throw new IllegalArgumentException(
                    "Tenant name cannot be empty"
            );
        }

        if (tenantCode.isBlank()) {

            throw new IllegalArgumentException(
                    "Tenant code cannot be empty"
            );
        }
    }
}