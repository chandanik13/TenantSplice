package com.tenantsplice.db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

public final class DatabaseConnection {

    private DatabaseConnection() {
    }

    public static Connection getConnection()
            throws SQLException {

        // Read database configuration
        String url = DatabaseConfig.getUrl();

        String username = DatabaseConfig.getUsername();

        String password = DatabaseConfig.getPassword();

        // Create connection properties
        Properties properties = new Properties();

        properties.setProperty("user", username);

        properties.setProperty("password", password);

        properties.setProperty("connectTimeout", "10");

        properties.setProperty(
                "ApplicationName",
                "TenantSplice"
        );

        // Establish database connection
        return DriverManager.getConnection(
                url,
                properties
        );
    }
}