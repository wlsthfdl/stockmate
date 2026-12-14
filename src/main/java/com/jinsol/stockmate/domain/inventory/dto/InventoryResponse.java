package com.jinsol.stockmate.domain.inventory.dto;

import com.jinsol.stockmate.domain.inventory.entity.Inventory;
import com.jinsol.stockmate.domain.product.entity.ProductOption;
import lombok.Getter;

@Getter
public class InventoryResponse {

    private final Long id;
    private final Long optionId;
    private final String optionName;
    private final String sku;
    private final Long productId;
    private final String productName;
    private final int quantity;

    public InventoryResponse(Inventory inventory) {
        ProductOption option = inventory.getOption();
        this.id = inventory.getId();
        this.optionId = option.getId();
        this.optionName = option.getName();
        this.sku = option.getSku();
        this.productId = option.getProduct().getId();
        this.productName = option.getProduct().getName();
        this.quantity = inventory.getQuantity();
    }

}
