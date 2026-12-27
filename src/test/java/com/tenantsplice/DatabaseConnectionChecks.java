package com.tenantsplice;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class DatabaseConnectionChecks {

    public static void main(String[] args) {

        String url = getRequiredVariable("DB_URL");

        String username = getRequiredVariable("DB_USER");

        String password = getRequiredVariable("DB_PASSWORD");

        String sql = """
                SELECT current_user, current_database()
                """;

        System.out.println("Connecting to PostgreSQL...");

        try (
                Connection connection =
                        DriverManager.getConnection(
                                url,
                                username,
                                password
                        );

                PreparedStatement statement =
                        connection.prepareStatement(sql);

                ResultSet result =
                        statement.executeQuery()
        ) {

            System.out.println(
                    "Database connection successful."
            );

            if (!result.next()) {

                throw new IllegalStateException(
                        "Database returned no result."
                );
            }

            String currentUser = result.getString(1);

            String databaseName = result.getString(2);

            System.out.println(
                    "Connected user: " + currentUser
            );

            System.out.println(
                    "Connected database: " + databaseName
            );

            if (!"tenantsplice_app".equals(currentUser)) {

                throw new IllegalStateException(
                        "Unexpected database user."
                );
            }

            if (!"tenantsplice".equals(databaseName)) {

                throw new IllegalStateException(
                        "Unexpected database name."
                );
            }

            System.out.println(
                    "Database connection check PASSED."
            );

        } catch (SQLException exception) {

            throw new IllegalStateException(
                    "Database connection check failed.",
                    exception
            );
        }
    }

    private static String getRequiredVariable(String name) {

        String value = System.getenv(name);

        if (value == null || value.isBlank()) {

            throw new IllegalStateException(
                    "Missing environment variable: " + name
            );
        }

        return value;
    }
}