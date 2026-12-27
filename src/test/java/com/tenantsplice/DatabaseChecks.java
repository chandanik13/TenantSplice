package com.tenantsplice;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import com.tenantsplice.db.DatabaseConnection;

public class DatabaseChecks {

    public static void main(String[] args) {

        System.out.println("=".repeat(50));

        System.out.println(
                "TenantSplice Database Connection Test"
        );

        System.out.println("=".repeat(50));

        try (Connection connection =
                     DatabaseConnection.getConnection()) {

            // Validate connection
            if (!connection.isValid(5)) {

                throw new IllegalStateException(
                        "Database connection is invalid"
                );
            }

            System.out.println(
                    "Database connected successfully."
            );

            // SQL query
            String sql = """
                    SELECT current_database() AS database_name,
                           current_user AS username,
                           version() AS database_version
                    """;

            try (PreparedStatement statement =
                         connection.prepareStatement(sql);

                 ResultSet result =
                         statement.executeQuery()) {

                if (!result.next()) {

                    throw new IllegalStateException(
                            "No result returned"
                    );
                }

                String database =
                        result.getString("database_name");

                String username =
                        result.getString("username");

                String version =
                        result.getString("database_version");

                // Verify database name
                if (!"tenantsplice".equals(database)) {

                    throw new IllegalStateException(
                            "Connected to incorrect database"
                    );
                }

                // Verify application user
                if (!"tenantsplice_app".equals(username)) {

                    throw new IllegalStateException(
                            "Connected using incorrect user"
                    );
                }

                System.out.println(
                        "Database Name: " + database
                );

                System.out.println(
                        "Username: " + username
                );

                System.out.println(
                        "Database Version: " + version
                );

                System.out.println(
                        "SQL query executed successfully."
                );
            }

            System.out.println(
                    "All database checks passed."
            );

        } catch (SQLException e) {

            System.err.println(
                    "Database operation failed."
            );

            System.err.println(
                    "SQL State: " + e.getSQLState()
            );

            System.exit(1);

        } catch (IllegalStateException e) {

            System.err.println(
                    "Error: " + e.getMessage()
            );

            System.exit(1);
        }
    }
}