package com.tenantsplice.service;

import java.sql.SQLException;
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

import com.tenantsplice.db.OrderRepository;
import com.tenantsplice.db.OrderRepository.CodedOrder;
import com.tenantsplice.dto.OrderResponse;

@RestController
@RequestMapping("/v1/tenants")
@Profile("local")
public class OrderController {

    @GetMapping("/{tenantId}/orders")
    public ResponseEntity<List<OrderResponse>> getOrders(

            @PathVariable("tenantId") UUID tenantId

    ) {

        try {

            Optional<List<CodedOrder>> result =
                    OrderRepository.findByTenantId(
                            tenantId
                    );

            if (result.isEmpty()) {

                return ResponseEntity
                        .notFound()
                        .build();
            }

            List<OrderResponse> response =
                    result.get()
                            .stream()
                            .map(row ->
                                    OrderResponse.from(
                                            row.order(),
                                            row.orderCode()
                                    )
                            )
                            .toList();

            return ResponseEntity.ok(response);

        } catch (SQLException exception) {

            System.err.println(
                    "Unable to retrieve orders. SQL state: "
                            + exception.getSQLState()
            );

            return ResponseEntity
                    .status(HttpStatus.SERVICE_UNAVAILABLE)
                    .build();
        }
    }
}