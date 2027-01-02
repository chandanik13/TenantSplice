package com.tenantsplice.backup;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

import com.tenantsplice.core.OrderBalanceValidator;
import com.tenantsplice.domain.CodedItem;
import com.tenantsplice.domain.OrderKey;
import com.tenantsplice.domain.RecoveryModel.Order;

public record TenantBackup(

        String backupId,

        int schemaVersion,

        Instant capturedAt,

        BackupTenant tenant,

        List<BackupOrder> orders

) {

    // Current backup format version

    public static final int VERSION = 1;

    // Validate backup information

    public TenantBackup {

        requireText(backupId, "Backup ID");

        if (schemaVersion != VERSION) {

            throw new IllegalArgumentException(
                    "Unsupported backup version"
            );
        }

        Objects.requireNonNull(
                capturedAt,
                "Missing capture time"
        );

        Objects.requireNonNull(
                tenant,
                "Missing tenant"
        );

        // Create an immutable copy

        orders = List.copyOf(orders);

        // Track duplicate order IDs

        Set<UUID> seen = new HashSet<>();

        for (BackupOrder row : orders) {

            Order order = row.order();

            // Verify tenant isolation

            if (!tenant.tenantId().equals(
                    order.tenantId())) {

                throw new IllegalArgumentException(
                        "Wrong tenant"
                );
            }

            // Reject duplicate orders

            if (!seen.add(order.orderId())) {

                throw new IllegalArgumentException(
                        "Duplicate order"
                );
            }
        }
    }


    // ==================================================
    // BACKUP TENANT
    // ==================================================

    public record BackupTenant(

            UUID tenantId,

            String tenantName,

            String tenantCode,

            Instant createdAt

    ) {

        public BackupTenant {

            Objects.requireNonNull(
                    tenantId,
                    "Missing tenant ID"
            );

            requireText(
                    tenantName,
                    "Tenant name"
            );

            requireText(
                    tenantCode,
                    "Tenant code"
            );

            Objects.requireNonNull(
                    createdAt,
                    "Missing tenant creation time"
            );
        }
    }


    // ==================================================
    // BACKUP ORDER
    // ==================================================

    public record BackupOrder(

            Order order,

            String orderCode,

            String currency,

            Instant createdAt,

            List<CodedItem> items

    ) {

        public BackupOrder {

            Objects.requireNonNull(
                    order,
                    "Missing order"
            );

            requireText(
                    orderCode,
                    "Order code"
            );

            // Match current database currency constraint

            if (!"INR".equals(currency)) {

                throw new IllegalArgumentException(
                        "Expected INR"
                );
            }

            Objects.requireNonNull(
                    createdAt,
                    "Missing order creation time"
            );

            // Create an immutable copy

            items = List.copyOf(items);

            // Create the expected composite key

            OrderKey key = new OrderKey(
                    order.tenantId(),
                    order.orderId()
            );

            // Track duplicate item IDs

            Set<UUID> seen = new HashSet<>();

            for (CodedItem row : items) {

                // Verify item ownership

                if (!key.equals(row.item().key())) {

                    throw new IllegalArgumentException(
                            "Wrong tenant or order"
                    );
                }

                // Reject duplicate items

                if (!seen.add(row.item().itemId())) {

                    throw new IllegalArgumentException(
                            "Duplicate item"
                    );
                }
            }
        }


        // Financial validation before recovery

        public BigDecimal validateBalance() {

            return OrderBalanceValidator.validate(

                    order,

                    items.stream()
                            .map(CodedItem::item)
                            .toList()
            );
        }
    }


    // ==================================================
    // COMMON TEXT VALIDATION
    // ==================================================

    private static void requireText(
            String value,
            String field) {

        if (value == null || value.isBlank()) {

            throw new IllegalArgumentException(
                    field + " is required"
            );
        }
    }
}