package com.jinsol.stockmate.domain.product.dto;

import com.jinsol.stockmate.domain.inventory.entity.Inventory;
import com.jinsol.stockmate.domain.product.entity.ProductOption;
import lombok.Getter;

// 상품 상세에 들어가는 옵션 하나 (재고 수량 대신 구매 가능 여부만 노출)
@Getter
public class OptionResponse {

    private final Long id;
    private final String name;
    private final String sku;
    private final int price;
    private final boolean inStock;

    public OptionResponse(Inventory inventory) {
        ProductOption option = inventory.getOption();
        this.id = option.getId();
        this.name = option.getName();
        this.sku = option.getSku();
        this.price = option.getPrice();
        this.inStock = inventory.getQuantity() > 0;
    }
}