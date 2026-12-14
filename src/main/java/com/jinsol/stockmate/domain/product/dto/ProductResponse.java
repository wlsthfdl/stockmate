package com.jinsol.stockmate.domain.product.dto;

import com.jinsol.stockmate.domain.product.entity.Product;
import com.jinsol.stockmate.domain.product.enums.ProductStatus;
import lombok.Getter;

@Getter
public class ProductResponse {

    private final Long id;
    private final String name;
    private final String description;
    private final int price;
    private final String currency;
    private final ProductStatus status;
    private final String categoryName;

    // inStock: 판매 가능한 옵션 재고가 하나라도 있는지 (서비스가 계산해서 넘겨줌)
    public ProductResponse(Product product, boolean inStock) {
        this.id = product.getId();
        this.name = product.getName();
        this.description = product.getDescription();
        this.price = product.getPrice();
        this.currency = product.getCurrency();
        this.status = displayStatus(product.getStatus(), inStock);
        this.categoryName = product.getCategory().getName();
    }

    // 저장된 상태가 판매중인데 재고가 없으면 품절로 표시 (품절은 저장하지 않고 계산)
    private static ProductStatus displayStatus(ProductStatus stored, boolean inStock) {
        if (stored == ProductStatus.ON_SALE && !inStock) {
            return ProductStatus.SOLD_OUT;
        }
        return stored;
    }
}