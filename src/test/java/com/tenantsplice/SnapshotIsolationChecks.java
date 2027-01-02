package com.tenantsplice;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import com.tenantsplice.db.DatabaseConnection;

public final class SnapshotIsolationChecks {

    public static void main(String[] args) throws SQLException {

        try (Connection reader =
                     DatabaseConnection.getConnection();

             Connection writer =
                     DatabaseConnection.getConnection()) {

            reader.setReadOnly(true);

            reader.setAutoCommit(false);

            writer.setAutoCommit(false);

            try {

                // Test 1 - Read Committed

                checkVisibility(
                        reader,
                        writer,
                        Connection.TRANSACTION_READ_COMMITTED,
                        true
                );

                // Test 2 - Repeatable Read

                checkVisibility(
                        reader,
                        writer,
                        Connection.TRANSACTION_REPEATABLE_READ,
                        false
                );

                // Test 3 - Rollback

                String id = transactionId(writer);

                checkStatus(reader, id, "in progress");

                reader.commit();

                writer.rollback();

                checkStatus(reader, id, "aborted");

                reader.commit();

                System.out.println("Rollback PASSED");

            } catch (SQLException |
                     RuntimeException |
                     AssertionError e) {

                rollback(reader, e);

                rollback(writer, e);

                throw e;
            }
        }

        System.out.println(
                "All snapshot isolation checks passed."
        );
    }

    private static void checkVisibility(
            Connection reader,
            Connection writer,
            int isolation,
            boolean expectedAfter
    ) throws SQLException {

        // Configure isolation level

        reader.setTransactionIsolation(isolation);

        // Start writer transaction and get transaction ID

        String id = transactionId(writer);

        // Check visibility before commit

        boolean before = visible(reader, id);

        // Commit writer transaction

        writer.commit();

        // Check visibility in the same reader transaction

        boolean after = visible(reader, id);

        // End reader transaction

        reader.commit();

        // Check visibility in a fresh transaction

        boolean fresh = visible(reader, id);

        // Verify actual commit status

        checkStatus(reader, id, "committed");

        reader.commit();

        String name =
                isolation == Connection.TRANSACTION_READ_COMMITTED
                        ? "READ COMMITTED"
                        : "REPEATABLE READ";

        System.out.printf(
                "%s | before=%b | after=%b | fresh=%b%n",
                name,
                before,
                after,
                fresh
        );

        if (before || after != expectedAfter || !fresh) {

            throw new AssertionError(
                    name + " visibility failed"
            );
        }
    }

    private static String transactionId(
            Connection connection
    ) throws SQLException {

        String sql = """
                SELECT pg_current_xact_id()::text
                """;

        try (PreparedStatement ps =
                     connection.prepareStatement(sql);

             ResultSet rs = ps.executeQuery()) {

            if (!rs.next()) {

                throw new AssertionError(
                        "Missing transaction ID"
                );
            }

            return rs.getString(1);
        }
    }

    private static boolean visible(
            Connection reader,
            String id
    ) throws SQLException {

        String sql = """
                SELECT pg_visible_in_snapshot(
                    CAST(? AS xid8),
                    pg_current_snapshot()
                )
                """;

        try (PreparedStatement ps =
                     reader.prepareStatement(sql)) {

            ps.setString(1, id);

            try (ResultSet rs = ps.executeQuery()) {

                if (!rs.next()) {

                    throw new AssertionError(
                            "Missing visibility result"
                    );
                }

                return rs.getBoolean(1);
            }
        }
    }

    private static void checkStatus(
            Connection reader,
            String id,
            String expected
    ) throws SQLException {

        String sql = """
                SELECT pg_xact_status(CAST(? AS xid8))
                """;

        try (PreparedStatement ps =
                     reader.prepareStatement(sql)) {

            ps.setString(1, id);

            try (ResultSet rs = ps.executeQuery()) {

                String actual =
                        rs.next() ? rs.getString(1) : null;

                if (!expected.equals(actual)) {

                    throw new AssertionError(
                            "Expected " + expected
                                    + ", got " + actual
                    );
                }
            }
        }
    }

    private static void rollback(
            Connection connection,
            Throwable original) {

        try {

            connection.rollback();

        } catch (SQLException e) {

            original.addSuppressed(e);
        }
    }
}