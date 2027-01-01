package com.tenantsplice.domain;

import java.util.Objects;

public record CodedItem(

        OrderItem item,

        String itemCode,

        String sku

) {

    public CodedItem {

        Objects.requireNonNull(
                item,
                "Missing order item"
        );

        if (itemCode == null ||
                itemCode.isBlank() ||
                sku == null ||
                sku.isBlank()) {

            throw new IllegalArgumentException(
                    "Item code and SKU are required"
            );
        }
    }
}