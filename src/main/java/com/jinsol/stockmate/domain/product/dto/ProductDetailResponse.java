package com.jinsol.stockmate.domain.product.dto;

import com.jinsol.stockmate.domain.inventory.entity.Inventory;
import com.jinsol.stockmate.domain.product.entity.Product;
import com.jinsol.stockmate.domain.product.enums.ProductStatus;
import lombok.Getter;

import java.util.List;

// 상품 상세 응답: 활성 옵션 전체 포함
@Getter
public class ProductDetailResponse {

    private final Long id;
    private final String name;
    private final String description;
    private final String currency;
    private final ProductStatus status;
    private final String categoryName;
    private final List<OptionResponse> options;

    // inventories: 이 상품의 활성 옵션 재고들 (옵션이 fetch join된 상태, 정렬 순서대로)
    public ProductDetailResponse(Product product, List<Inventory> inventories) {
        this.id = product.getId();
        this.name = product.getName();
        this.description = product.getDescription();
        this.currency = product.getCurrency();
        this.categoryName = product.getCategory().getName();
        this.options = inventories.stream().map(OptionResponse::new).toList();

        boolean inStock = this.options.stream().anyMatch(OptionResponse::isInStock);
        this.status = product.getStatus().displayFor(inStock);
    }
}
