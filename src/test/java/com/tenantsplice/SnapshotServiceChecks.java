package com.tenantsplice;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import com.tenantsplice.db.DatabaseConnection;
import com.tenantsplice.service.SnapshotService;

public final class SnapshotServiceChecks {

    public static void main(String[] args)
            throws SQLException {

        System.out.println("=".repeat(60));

        System.out.println(
                "TenantSplice Snapshot Service Checks"
        );

        System.out.println("=".repeat(60));

        // Test 1 - Successful transaction

        Probe success = new Probe();

        int result = SnapshotService.read(connection -> {

            success.capture(connection);

            return 42;
        });

        // Verify returned value

        if (result != 42) {

            throw new AssertionError(
                    "Callback result lost"
            );
        }

        // Verify successful commit and connection closure

        success.verify("committed");

        System.out.println(
                "Return value, commit and close PASSED"
        );


        // Test 2 - Validation failure

        Probe failure = new Probe();

        IllegalStateException expected =
                new IllegalStateException(
                        "Invalid balance"
                );

        try {

            SnapshotService.read(connection -> {

                failure.capture(connection);

                throw expected;
            });

            throw new AssertionError(
                    "Validation failure swallowed"
            );

        } catch (IllegalStateException actual) {

            // Verify original exception is preserved

            if (actual != expected ||
                    actual.getSuppressed().length != 0) {

                throw actual;
            }
        }

        // Verify rollback

        failure.verify("aborted");

        System.out.println(
                "Validation failure, rollback and close PASSED"
        );


        // Test 3 - SQL failure

        Probe sqlFailure = new Probe();

        try {

            SnapshotService.read(connection -> {

                sqlFailure.capture(connection);

                // Deliberately generate a database error

                try (var statement =
                             connection.createStatement()) {

                    statement.execute(
                            "SELECT 1 / 0"
                    );
                }

                throw new AssertionError(
                        "Expected division by zero"
                );
            });

        } catch (SQLException e) {

            // PostgreSQL division-by-zero error code

            if (!"22012".equals(e.getSQLState())
                    || e.getSuppressed().length != 0) {

                throw e;
            }
        }

        // Verify failed transaction status

        sqlFailure.verify("aborted");

        System.out.println(
                "SQL failure and close PASSED"
        );

        System.out.println("=".repeat(60));

        System.out.println(
                "All snapshot service checks passed."
        );

        System.out.println("=".repeat(60));
    }


    // ==================================================
    // TRANSACTION PROBE
    // ==================================================

    private static final class Probe {

        private Connection used;

        private String id;

        // Capture connection and transaction ID

        void capture(Connection connection)
                throws SQLException {

            used = connection;

            String sql = """
                    SELECT pg_current_xact_id()::text
                    """;

            try (PreparedStatement statement =
                         connection.prepareStatement(sql);

                 ResultSet result =
                         statement.executeQuery()) {

                if (!result.next()) {

                    throw new AssertionError(
                            "Missing transaction ID"
                    );
                }

                id = result.getString(1);
            }
        }


        // Verify transaction status and connection closure

        void verify(String expected)
                throws SQLException {

            // Verify connection has been closed

            if (used == null || !used.isClosed()) {

                throw new AssertionError(
                        "Service connection was not closed"
                );
            }

            // Check transaction status independently

            String sql = """
                    SELECT pg_xact_status(
                        CAST(? AS xid8)
                    )
                    """;

            try (Connection observer =
                         DatabaseConnection.getConnection();

                 PreparedStatement statement =
                         observer.prepareStatement(sql)) {

                statement.setString(1, id);

                try (ResultSet result =
                             statement.executeQuery()) {

                    String actual =
                            result.next()
                                    ? result.getString(1)
                                    : null;

                    if (!expected.equals(actual)) {

                        throw new AssertionError(
                                "Expected "
                                + expected
                                + ", got "
                                + actual
                        );
                    }
                }
            }
        }
    }
}