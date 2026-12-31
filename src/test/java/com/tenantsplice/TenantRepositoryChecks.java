package com.tenantsplice;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.tenantsplice.domain.Tenant;
import com.tenantsplice.repository.TenantRepository;

public class TenantRepositoryChecks {

    public static void main(String[] args) throws Exception {

        TenantRepository repository =
                new TenantRepository();

        UUID tenantA = UUID.fromString(
                "aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa"
        );

        UUID tenantB = UUID.fromString(
                "bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb"
        );

        System.out.println(
                "Starting tenant repository checks..."
        );

        // Test 1: Retrieve all tenants

        List<Tenant> tenants = repository.findAll();

        if (tenants.size() != 2) {

            throw new AssertionError(
                    "Expected 2 tenants but found "
                            + tenants.size()
            );
        }

        System.out.println(
                "Tenant count PASSED"
        );

        // Display actual database records

        for (Tenant tenant : tenants) {

            System.out.println(
                    tenant.tenantId()
                            + " | "
                            + tenant.tenantName()
            );
        }

        // Test 2: Check sorting

        if (!tenants.get(0).tenantId().equals(tenantB)
                || !tenants.get(1).tenantId().equals(tenantA)) {

            throw new AssertionError(
                    "Tenant sorting failed"
            );
        }

        System.out.println(
                "Tenant sorting PASSED"
        );

        // Test 3: Retrieve Sahyadri Goods

        Tenant firstTenant =
                repository.findById(tenantA)
                        .orElseThrow(
                                () -> new AssertionError(
                                        "Tenant A missing"
                                )
                        );

        if (!firstTenant.tenantName()
                .equals("Sahyadri Goods")
                || !firstTenant.tenantId().equals(tenantA)) {

            throw new AssertionError(
                    "Incorrect Tenant A"
            );
        }

        System.out.println(
                "Tenant A lookup PASSED"
        );

        // Test 4: Retrieve Deccan Studio

        Tenant secondTenant =
                repository.findById(tenantB)
                        .orElseThrow(
                                () -> new AssertionError(
                                        "Tenant B missing"
                                )
                        );

        if (!secondTenant.tenantName()
                .equals("Deccan Studio")
                || !secondTenant.tenantId().equals(tenantB)) {

            throw new AssertionError(
                    "Incorrect Tenant B"
            );
        }

        System.out.println(
                "Tenant B lookup PASSED"
        );

        // Test 5: Missing tenant

        UUID missingId = UUID.fromString(
                "cccccccc-cccc-4ccc-8ccc-cccccccccccc"
        );

        Optional<Tenant> missingTenant =
                repository.findById(missingId);

        if (missingTenant.isPresent()) {

            throw new AssertionError(
                    "Unexpected tenant found"
            );
        }

        System.out.println(
                "Missing tenant PASSED"
        );

        // Test 6: Null ID validation

        try {

            repository.findById(null);

            throw new AssertionError(
                    "Null tenant ID accepted"
            );

        } catch (NullPointerException expected) {

            System.out.println(
                    "Null tenant ID rejected"
            );
        }

        // Test 7: Immutable list

        try {

            tenants.clear();

            throw new AssertionError(
                    "Tenant list was mutable"
            );

        } catch (UnsupportedOperationException expected) {

            System.out.println(
                    "Immutable list PASSED"
            );
        }

        // Test 8: Invalid tenant name

        try {

           new Tenant(tenantA, "   ", "TNT001");

            throw new AssertionError(
                    "Blank tenant name accepted"
            );

        } catch (IllegalArgumentException expected) {

            System.out.println(
                    "Blank tenant name rejected"
            );
        }

        System.out.println(
                "All 8 tenant repository checks passed."
        );
    }
}