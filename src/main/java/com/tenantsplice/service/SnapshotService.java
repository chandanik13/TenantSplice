package com.tenantsplice.service;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Objects;

import com.tenantsplice.db.DatabaseConnection;

public final class SnapshotService {

    private SnapshotService() {
    }

    // Define the database operation

    @FunctionalInterface
    public interface SnapshotWork<T> {

        T execute(Connection connection)
                throws SQLException;
    }

    // Execute operations inside a consistent snapshot

    public static <T> T read(
            SnapshotWork<T> work)
            throws SQLException {

        // Validate operation

        Objects.requireNonNull(
                work,
                "Snapshot work is required"
        );

        // Create a database connection

        try (Connection connection =
                     DatabaseConnection.getConnection()) {

            // Configure read-only transaction

            connection.setReadOnly(true);

            // Configure consistent snapshot

            connection.setTransactionIsolation(
                    Connection.TRANSACTION_REPEATABLE_READ
            );

            // Disable automatic commits

            connection.setAutoCommit(false);

            try {

                // Execute the provided database operation

                T result = work.execute(connection);

                // Successfully complete transaction

                connection.commit();

                // Return the result

                return result;

            } catch (SQLException |
                     RuntimeException |
                     Error failure) {

                // Roll back failed transaction

                try {

                    connection.rollback();

                } catch (SQLException rollbackError) {

                    failure.addSuppressed(
                            rollbackError
                    );
                }

                // Preserve original exception

                throw failure;
            }
        }
    }
}