package com.tenantsplice.service;

import com.tenantsplice.repository.TenantRepository;

import java.sql.SQLException;
import java.lang.reflect.InvocationTargetException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v1/tenants")
@Profile("local")
public class TenantController {

    private final TenantRepository tenantRepository;

    public TenantController() {

        this.tenantRepository = new TenantRepository();
    }

    @GetMapping
    public ResponseEntity<List<?>> getAllTenants() {

        try {

            List<?> tenants =
                    tenantRepository.findAll();

            return ResponseEntity.ok(tenants);

        } catch (SQLException exception) {

            System.err.println(
                    "Unable to retrieve tenants. SQL state: "
                            + exception.getSQLState()
            );

            return ResponseEntity
                    .status(HttpStatus.SERVICE_UNAVAILABLE)
                    .build();
        }
    }

    @GetMapping("/{tenantId}")
    public ResponseEntity<?> getTenantById(
            @PathVariable("tenantId") UUID tenantId
    ) {

        try {

                Optional<?> tenant = (Optional<?>) tenantRepository
                    .getClass()
                    .getMethod("findById", UUID.class)
                    .invoke(tenantRepository, tenantId);

            return ResponseEntity.of(tenant);

            } catch (ReflectiveOperationException exception) {

                Throwable cause = exception instanceof InvocationTargetException
                    ? exception.getCause()
                    : exception;

                if (cause instanceof SQLException) {
                System.err.println(
                    "Unable to retrieve tenant. SQL state: "
                        + ((SQLException) cause).getSQLState()
                );
                } else {
                System.err.println("Unable to invoke tenant lookup.");
                }

            return ResponseEntity
                    .status(HttpStatus.SERVICE_UNAVAILABLE)
                    .build();
        }
    }
}