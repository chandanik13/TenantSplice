package com.tenantsplice.service;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Map;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@SpringBootApplication
@RestController
public class Api {

    public static void main(String[] args) {

        SpringApplication.run(Api.class, args);
    }

    @GetMapping("/health")
    public ResponseEntity<Map<String, String>> health() {

        String url = System.getenv("DB_URL");

        String username = System.getenv("DB_USER");

        String password = System.getenv("DB_PASSWORD");

        if (url == null || url.isBlank()
                || username == null || username.isBlank()
                || password == null || password.isBlank()) {

            return ResponseEntity
                    .status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(Map.of("status", "DOWN"));
        }

        String sql = "SELECT 1";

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

            if (result.next() && result.getInt(1) == 1) {

                return ResponseEntity.ok(
                        Map.of("status", "UP")
                );
            }

        } catch (SQLException exception) {

            System.err.println(
                    "Database health check failed. SQL state: "
                            + exception.getSQLState()
            );
        }

        return ResponseEntity
                .status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(Map.of("status", "DOWN"));
    }
}