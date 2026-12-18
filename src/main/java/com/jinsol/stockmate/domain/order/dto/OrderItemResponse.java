package com.jinsol.stockmate.domain.order.dto;

import com.jinsol.stockmate.domain.order.entity.OrderItem;
import lombok.Getter;

@Getter
public class OrderItemResponse {

    private final Long optionId;
    private final String productName;   // 주문 당시 상품명 (스냅샷)
    private final String optionName;    // 주문 당시 옵션명 (스냅샷)
    private final int quantity;
    private final int price;            // 주문 당시 가격 (스냅샷)

    public OrderItemResponse(OrderItem orderItem) {
        this.optionId = orderItem.getOption().getId();
        this.productName = orderItem.getProductName();
        this.optionName = orderItem.getOptionName();
        this.quantity = orderItem.getQuantity();
        this.price = orderItem.getPrice();
    }
}