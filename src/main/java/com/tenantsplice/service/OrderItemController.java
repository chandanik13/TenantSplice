package com.tenantsplice.service;

import java.sql.SQLException;
import java.util.Optional;
import java.util.UUID;

import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.tenantsplice.db.OrderItemRepository;
import com.tenantsplice.db.OrderItemRepository.OrderWithItems;
import com.tenantsplice.domain.OrderKey;
import com.tenantsplice.dto.OrderDetailsResponse;


@RestController
@RequestMapping("/v1/tenants")
@Profile("local")
public class OrderItemController {


    // Retrieve one order with all its products

    @GetMapping("/{tenantId}/orders/{orderId}/items")

    public ResponseEntity<OrderDetailsResponse> getOrderItems(

            @PathVariable("tenantId")
            UUID tenantId,

            @PathVariable("orderId")
            UUID orderId

    ) {

        try {

            // Create composite order key

            OrderKey key = new OrderKey(

                    tenantId,

                    orderId
            );


            // Retrieve order details

            Optional<OrderWithItems> result =
                    OrderItemRepository
                            .findDetailsByOrderKey(key);


            // Handle missing order

            if (result.isEmpty()) {

                return ResponseEntity
                        .notFound()
                        .build();
            }


            // Extract order information

            OrderWithItems details =
                    result.get();


            // Calculate balance and create DTO

            OrderDetailsResponse response =
                    OrderDetailsResponse.from(

                            details.order(),

                            details.orderCode(),

                            details.items()
                    );


            // Return successful response

            return ResponseEntity.ok(response);


        } catch (SQLException exception) {

            System.err.println(

                    "Unable to retrieve order items. SQL state: "

                            + exception.getSQLState()
            );

            return ResponseEntity
                    .status(HttpStatus.SERVICE_UNAVAILABLE)
                    .build();


        } catch (IllegalArgumentException |
                 IllegalStateException exception) {

            System.err.println(
                    "Order data validation failed."
            );

            return ResponseEntity
                    .status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .build();
        }
    }
}