package com.tenantsplice.db;

public final class DatabaseConfig {

    private DatabaseConfig() {
    }

    // Default local database URL
    private static final String DEFAULT_URL =
            "jdbc:postgresql://localhost:5432/tenantsplice";

    // Get database URL
    public static String getUrl() {

        String url = System.getenv("DB_URL");

        if (url == null || url.isBlank()) {
            return DEFAULT_URL;
        }

        return url;
    }

    // Get database username
    public static String getUsername() {

        String username = System.getenv("DB_USER");

        if (username == null || username.isBlank()) {

            throw new IllegalStateException(
                    "DB_USER environment variable is missing"
            );
        }

        return username;
    }

    // Get database password
    public static String getPassword() {

        String password = System.getenv("DB_PASSWORD");

        if (password == null || password.isBlank()) {

            throw new IllegalStateException(
                    "DB_PASSWORD environment variable is missing"
            );
        }

        return password;
    }
}