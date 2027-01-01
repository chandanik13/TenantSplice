package com.tenantsplice.dto;

import java.math.BigDecimal;
import java.util.UUID;

import com.tenantsplice.domain.CodedItem;
import com.tenantsplice.domain.OrderItem;

public record OrderItemResponse(

        UUID itemId,

        String itemCode,

        String sku,

        int quantity,

        String unitPrice,

        String lineTotal

) {

    public static OrderItemResponse from(
            CodedItem row
    ) {

        OrderItem item = row.item();

        return new OrderItemResponse(

                item.itemId(),

                row.itemCode(),

                row.sku(),

                item.quantity(),

                BigDecimal.valueOf(
                        item.unitPricePaise(),
                        2
                ).toPlainString(),

                item.lineTotal().toPlainString()

        );
    }
}