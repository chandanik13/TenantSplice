package com.tenantsplice;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.tenantsplice.backup.TenantBackup;
import com.tenantsplice.backup.TenantBackup.BackupOrder;
import com.tenantsplice.backup.TenantBackup.BackupTenant;
import com.tenantsplice.domain.CodedItem;
import com.tenantsplice.domain.OrderItem;
import com.tenantsplice.domain.OrderKey;
import com.tenantsplice.domain.RecoveryModel.Order;

public final class TenantBackupChecks {
    private static final Instant CREATED = Instant.parse("2026-12-01T10:00:00.123456Z");
    private static final Instant CAPTURED = Instant.parse("2027-01-02T12:00:00Z");
    private static final String ID = "bk-" + "a".repeat(32);

    public static void main(String[] args) {
        UUID a = UUID.randomUUID();
        UUID b = UUID.randomUUID();
        UUID shared = UUID.randomUUID();
        BackupTenant tenant = new BackupTenant(a, " Demo Shop ", "TNT001", CREATED);
        Order order = new Order(a, shared, "PAID", 120_000L);
        OrderKey key = new OrderKey(a, shared);
        CodedItem keyboard = item(key, "ITM001", "KEYBOARD", 1, 50_000L);
        CodedItem mouse = item(key, "ITM002", "MOUSE", 1, 30_000L);
        CodedItem hub = item(key, "ITM003", "USB-HUB", 1, 40_000L);

        var items = new ArrayList<>(List.of(keyboard, mouse, hub));
        BackupOrder row = new BackupOrder(order, "ORD101", "INR", CREATED, items);
        var rows = new ArrayList<>(List.of(row));
        TenantBackup backup = new TenantBackup(ID, 1, CAPTURED, tenant, rows);
        items.clear();
        rows.clear();

        check(backup.orders().size() == 1 && row.items().size() == 3,
                "Defensive copies");
        check(backup.tenant().tenantName().equals(" Demo Shop ")
                && backup.tenant().createdAt().equals(CREATED)
                && row.createdAt().equals(CREATED)
                && backup.capturedAt().equals(CAPTURED)
                && row.items().getFirst().sku().equals("KEYBOARD"),
                "Original text, timestamps and SKU");
        check(row.validateBalance().compareTo(new BigDecimal("1200.00")) == 0,
                "TNT001 / ORD101 INR 1200.00");

        BackupTenant other = new BackupTenant(b, "Other Shop", "TNT002", CREATED);
        CodedItem speaker = item(new OrderKey(b, shared), "ITM009", "SPEAKER", 1, 99_900L);
        BackupOrder otherRow = new BackupOrder(new Order(b, shared, "PAID", 99_900L),
                "ORD101", "INR", CREATED, List.of(speaker));
        TenantBackup second = new TenantBackup("bk-" + "b".repeat(32), 1, CAPTURED,
                other, List.of(otherRow));
        check(second.orders().getFirst().validateBalance()
                .compareTo(new BigDecimal("999.00")) == 0, "TNT002 / ORD101 INR 999.00");

        reject("Wrong tenant", () -> new TenantBackup(ID, 1, CAPTURED,
                tenant, List.of(otherRow)));
        reject("Wrong tenant or order", () -> new BackupOrder(order, "ORD101",
                "INR", CREATED, List.of(speaker)));
        CodedItem wrongOrder = item(new OrderKey(a, UUID.randomUUID()),
                "ITM010", "CABLE", 1, 100L);
        reject("Wrong tenant or order", () -> new BackupOrder(order, "ORD101",
                "INR", CREATED, List.of(wrongOrder)));
        reject("Duplicate order", () -> new TenantBackup(ID, 1, CAPTURED,
                tenant, List.of(row, row)));
        reject("Duplicate item", () -> new BackupOrder(order, "ORD101",
                "INR", CREATED, List.of(keyboard, keyboard)));
        reject("Unsupported backup version", () -> new TenantBackup(ID, 2, CAPTURED,
                tenant, List.of(row)));
        reject("Expected INR", () -> new BackupOrder(order, "ORD101",
                "USD", CREATED, List.of(keyboard)));

        BackupOrder partial = new BackupOrder(order, "ORD101", "INR", CREATED,
                List.of(keyboard, mouse));
        reject("Total mismatch", partial::validateBalance);
        BackupOrder empty = new BackupOrder(order, "ORD101", "INR", CREATED, List.of());
        reject("No items", empty::validateBalance);
        check(new TenantBackup(ID, 1, CAPTURED, tenant, List.of()).orders().isEmpty(),
                "Tenant with zero orders");

        var many = new ArrayList<BackupOrder>();
        for (int i = 1; i <= 101; i++) {
            UUID id = UUID.randomUUID();
            many.add(new BackupOrder(new Order(a, id, "PAID", 200L),
                    "ORD" + (1000 + i), "INR", CREATED,
                    List.of(item(new OrderKey(a, id), "ITM" + (1000 + i), "PEN", 2, 100L))));
        }
        check(new TenantBackup(ID, 1, CAPTURED, tenant, many).orders().size() == 101,
                "101 orders in one backup");
        System.out.println("All tenant backup model checks passed.");
    }

    private static CodedItem item(OrderKey key, String code, String sku,
                                  int quantity, long pricePaise) {
        return new CodedItem(new OrderItem(key, UUID.randomUUID(), quantity, pricePaise),
                code, sku);
    }

    private static void check(boolean ok, String label) {
        if (!ok) {
            throw new AssertionError(label);
        }
        System.out.println(label + " PASSED");
    }

    private static void reject(String reason, Runnable operation) {
        try {
            operation.run();
            throw new AssertionError("Expected rejection: " + reason);
        } catch (IllegalArgumentException e) {
            if (!reason.equals(e.getMessage())) {
                throw e;
            }
            System.out.println(reason + " rejected");
        }
    }
}
