package com.tenantsplice;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.UUID;

import com.tenantsplice.backup.TenantBackup;
import com.tenantsplice.backup.TenantBackup.BackupOrder;
import com.tenantsplice.backup.TenantBackupRepository;
import com.tenantsplice.domain.CodedItem;
import com.tenantsplice.service.SnapshotService;

public final class TenantBackupRepositoryChecks {
    public static void main(String[] args) throws SQLException {
        List<TenantBackup> backups = SnapshotService.read(connection -> {
            TenantBackup a = load(connection, "TNT001", "bk-" + "a".repeat(32));
            TenantBackup b = load(connection, "TNT002", "bk-" + "b".repeat(32));

            check(TenantBackupRepository.findByTenantCode(connection,
                    "UNKNOWN_" + UUID.randomUUID(), "bk-" + "c".repeat(32)).isEmpty(),
                    "Unknown tenant");
            check(!connection.isClosed() && !connection.getAutoCommit(),
                    "Caller connection still open with auto-commit off");
            return List.of(a, b);
        });

        // Fully loaded objects remain usable after SnapshotService closes the connection.
        TenantBackup a = backups.getFirst();
        TenantBackup b = backups.getLast();
        verify(a, 4, 8, "2400.00");
        verify(b, 1, 1, "999.00");

        BackupOrder first = findOrder(a, "ORD101");
        BackupOrder second = findOrder(b, "ORD101");
        check(!a.tenant().tenantId().equals(b.tenant().tenantId())
                && first.order().orderId().equals(second.order().orderId()),
                "Shared order UUID in two tenants");
        check(first.items().stream().map(CodedItem::sku).toList()
                .equals(List.of("KEYBOARD", "MOUSE", "USB-HUB")),
                "TNT001 products");
        check(first.items().getFirst().itemCode().equals("ITM001")
                && first.items().getFirst().item().unitPricePaise() == 50_000L,
                "Keyboard code and price");
        check(second.items().size() == 1
                && second.items().getFirst().itemCode().equals("ITM009")
                && second.items().getFirst().sku().equals("SPEAKER"),
                "TNT002 speaker isolated");
        check(findOrder(a, "ORD104").order().status().equals("SHIPPED"),
                "Shipped order preserved");
        System.out.println("All tenant backup repository checks passed.");
    }

    private static TenantBackup load(Connection connection, String code, String id)
            throws SQLException {
        TenantBackup backup = TenantBackupRepository.findByTenantCode(connection, code, id)
                .orElseThrow(() -> new AssertionError("Missing fixture " + code));
        check(code.equals(backup.tenant().tenantCode()) && id.equals(backup.backupId())
                && backup.schemaVersion() == TenantBackup.VERSION, code + " metadata");
        return backup;
    }

    private static BackupOrder findOrder(TenantBackup backup, String code) {
        return backup.orders().stream().filter(row -> code.equals(row.orderCode()))
                .findFirst().orElseThrow(() -> new AssertionError("Missing " + code));
    }

    private static void verify(TenantBackup backup, int orders, int items, String amount) {
        int count = 0;
        BigDecimal total = BigDecimal.ZERO;
        for (BackupOrder row : backup.orders()) {
            count += row.items().size();
            total = total.add(row.validateBalance());
        }
        String code = backup.tenant().tenantCode();
        check(backup.orders().size() == orders && count == items
                && total.compareTo(new BigDecimal(amount)) == 0, code + " balance");
        System.out.printf("%s | orders=%d | items=%d | INR %s%n",
                code, orders, items, total.toPlainString());
    }

    private static void check(boolean ok, String label) {
        if (!ok) {
            throw new AssertionError(label);
        }
        System.out.println(label + " PASSED");
    }
}
