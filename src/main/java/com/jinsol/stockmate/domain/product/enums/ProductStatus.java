package com.jinsol.stockmate.domain.product.enums;

import java.util.List;

public enum ProductStatus {
    ON_SALE,    // 판매중
    SOLD_OUT,   // 품절: DB에 저장하지 않음. 응답을 만들 때 옵션 재고를 보고 계산해서 표시
    HIDDEN,     // 비공개(판매 중지)
    DELETED;    // 삭제


    // 손님에게 노출되는 "저장된" 상태 (화이트리스트)
    public static List<ProductStatus> customerVisible() {
        return List.of(ON_SALE);
    }

    public boolean isVisibleToCustomer() {
        return customerVisible().contains(this);
    }

    // 응답에 보여 줄 상태: 저장된 상태가 판매중인데 재고가 없으면 품절 (품절은 저장하지 않고 계산)
    public ProductStatus displayFor(boolean inStock) {
        if (this == ON_SALE && !inStock) {
            return SOLD_OUT;
        }
        return this;
    }
}