package com.tenantsplice.backup;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.tenantsplice.backup.TenantBackup.BackupOrder;
import com.tenantsplice.backup.TenantBackup.BackupTenant;
import com.tenantsplice.domain.CodedItem;
import com.tenantsplice.domain.OrderItem;
import com.tenantsplice.domain.OrderKey;
import com.tenantsplice.domain.RecoveryModel.Order;

public final class TenantBackupRepository {
    private TenantBackupRepository() {}

    // Each order's rows must stay together for the grouping loop below.
    private static final String SQL = """
            SELECT statement_timestamp() AS captured_at,
                   t.tenant_id, t.tenant_code, t.tenant_name,
                   t.created_at AS tenant_created_at,
                   o.order_id, o.order_code, o.status, o.currency, o.total_paise,
                   o.created_at AS order_created_at,
                   i.tenant_id AS item_tenant_id, i.order_id AS item_order_id,
                   i.item_id, i.item_code, i.sku, i.quantity, i.price_paise
            FROM public.tenants t
            LEFT JOIN public.orders o
              ON o.tenant_id = t.tenant_id
            LEFT JOIN public.order_items i
              ON i.tenant_id = o.tenant_id AND i.order_id = o.order_id
            WHERE t.tenant_code = ?
            ORDER BY t.tenant_id, o.order_code, o.order_id, i.item_code, i.item_id
            """;

    // SnapshotService owns the connection, transaction and cleanup.
    public static Optional<TenantBackup> findByTenantCode(
            Connection connection, String tenantCode, String backupId) throws SQLException {
        Objects.requireNonNull(connection, "Missing connection");
        if (tenantCode == null || tenantCode.isBlank()) {
            throw new IllegalArgumentException("Tenant code is required");
        }
        if (backupId == null || backupId.isBlank()) {
            throw new IllegalArgumentException("Backup ID is required");
        }

        try (var ps = connection.prepareStatement(SQL)) {
            ps.setString(1, tenantCode);
            ps.setFetchSize(100);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }

                var tenant = new BackupTenant(rs.getObject("tenant_id", UUID.class),
                        rs.getString("tenant_name"), rs.getString("tenant_code"),
                        instant(rs, "tenant_created_at"));
                Instant capturedAt = instant(rs, "captured_at");
                List<BackupOrder> orders = readOrders(rs, tenant.tenantId());

                return Optional.of(new TenantBackup(backupId, TenantBackup.VERSION,
                        capturedAt, tenant, orders));
            }
        }
    }

    // The cursor starts on the first row. Each iteration consumes one order.
    private static List<BackupOrder> readOrders(ResultSet rs, UUID tenantId)
            throws SQLException {
        List<BackupOrder> orders = new ArrayList<>();
        boolean more = true;
        while (more) {
            UUID orderId = rs.getObject("order_id", UUID.class);
            if (!tenantId.equals(rs.getObject("tenant_id", UUID.class))) {
                throw new SQLException("Tenant code matched multiple tenants");
            }
            if (orderId == null) {
                // A tenant with no orders still produces one LEFT JOIN row.
                if (rs.next()) {
                    throw new SQLException("Unexpected rows for empty tenant");
                }
                break;
            }

            var order = new Order(tenantId, orderId, rs.getString("status"),
                    rs.getLong("total_paise"));
            String code = rs.getString("order_code");
            String currency = rs.getString("currency");
            Instant createdAt = instant(rs, "order_created_at");
            List<CodedItem> items = new ArrayList<>();

            do {
                UUID itemId = rs.getObject("item_id", UUID.class);
                if (itemId != null) {
                    var key = new OrderKey(rs.getObject("item_tenant_id", UUID.class),
                            rs.getObject("item_order_id", UUID.class));
                    var item = new OrderItem(key, itemId, rs.getInt("quantity"),
                            rs.getLong("price_paise"));
                    items.add(new CodedItem(item, rs.getString("item_code"),
                            rs.getString("sku")));
                }
                more = rs.next();
            } while (more && orderId.equals(rs.getObject("order_id", UUID.class))
                    && tenantId.equals(rs.getObject("tenant_id", UUID.class)));

            orders.add(new BackupOrder(order, code, currency, createdAt, items));
        }
        return orders;
    }

    private static Instant instant(ResultSet rs, String column) throws SQLException {
        return rs.getObject(column, OffsetDateTime.class).toInstant();
    }
}