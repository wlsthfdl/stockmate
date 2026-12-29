package com.jinsol.stockmate.domain.product.dto;

import com.jinsol.stockmate.domain.product.entity.Product;
import com.jinsol.stockmate.domain.product.enums.ProductStatus;
import lombok.Getter;

// 상품 목록용 응답: 가격은 옵션 가격 범위로 표시
@Getter
public class ProductResponse {

    private final Long id;
    private final String name;
    private final String description;
    private final String currency;
    private final ProductStatus status;
    private final String categoryName;
    private final Integer minPrice;   // 활성 옵션 중 최저가
    private final Integer maxPrice;   // 활성 옵션 중 최고가 (모든 옵션 가격이 같으면 minPrice와 같음)

    public ProductResponse(Product product, boolean inStock, Integer minPrice, Integer maxPrice) {
        this.id = product.getId();
        this.name = product.getName();
        this.description = product.getDescription();
        this.currency = product.getCurrency();
        this.status = product.getStatus().displayFor(inStock);
        this.categoryName = product.getCategory().getName();
        this.minPrice = minPrice;
        this.maxPrice = maxPrice;
    }
}