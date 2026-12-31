package com.tenantsplice.repository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.tenantsplice.db.DatabaseConnection;
import com.tenantsplice.domain.Tenant;

public final class TenantRepository {

    public List<Tenant> findAll()
            throws SQLException {

        String sql = """
                SELECT
                    tenant_id,
                    tenant_name,
                    tenant_code
                FROM public.tenants
                ORDER BY tenant_name, tenant_id
                """;

        List<Tenant> tenants = new ArrayList<>();

        try (

                Connection connection =
                        DatabaseConnection.getConnection();

                PreparedStatement statement =
                        connection.prepareStatement(sql);

                ResultSet result =
                        statement.executeQuery()

        ) {

            while (result.next()) {

                Tenant tenant = mapTenant(result);

                tenants.add(tenant);
            }
        }

        return List.copyOf(tenants);
    }

    public Optional<Tenant> findById(
            UUID tenantId
    ) throws SQLException {

        Objects.requireNonNull(
                tenantId,
                "Tenant ID cannot be null"
        );

        String sql = """
                SELECT
                    tenant_id,
                    tenant_name,
                    tenant_code
                FROM public.tenants
                WHERE tenant_id = ?
                """;

        try (

                Connection connection =
                        DatabaseConnection.getConnection();

                PreparedStatement statement =
                        connection.prepareStatement(sql)

        ) {

            statement.setObject(1, tenantId);

            try (

                    ResultSet result =
                            statement.executeQuery()

            ) {

                if (result.next()) {

                    return Optional.of(
                            mapTenant(result)
                    );
                }

                return Optional.empty();
            }
        }
    }

    private Tenant mapTenant(
            ResultSet result
    ) throws SQLException {

        UUID tenantId =
                result.getObject(
                        "tenant_id",
                        UUID.class
                );

        String tenantName =
                result.getString("tenant_name");

        String tenantCode =
                result.getString("tenant_code");

        return new Tenant(

                tenantId,

                tenantName,

                tenantCode

        );
    }
}