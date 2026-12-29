package com.jinsol.stockmate.domain.product.entity;

import com.jinsol.stockmate.domain.category.entity.Category;
import com.jinsol.stockmate.domain.product.enums.ProductStatus;
import com.jinsol.stockmate.global.common.BaseEntity;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/*
Table products {
  id bigint [pk]
  category_id bigint [ref: > categories.id]
  name varchar(100)
  description varchar(500)
  currency varchar(3)    // 옵션 가격들의 통화
  status enum            // 관리자의 판매 의사만 저장 (품절은 옵션 재고로 계산)
}
가격은 옵션(product_options.price)에만 있음
*/
@Entity
@Table(name = "products")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Product extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(length = 500)
    private String description;

    @Column(nullable = false, length = 3)
    private String currency;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ProductStatus status;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id", nullable = false)
    private Category category;

    @Builder
    public Product(String name, String description, String currency, ProductStatus status, Category category) {
        this.name = name;
        this.description = description;
        this.currency = currency;
        this.status = status;
        this.category = category;
    }

    public void changeName(String name) {
        this.name = name;
    }

    public void changeDescription(String description) {
        this.description = description;
    }

    public void changeCurrency(String currency) {
        this.currency = currency;
    }

    public void changeCategory(Category category) {
        this.category = category;
    }

    // 소프트 삭제: 행은 남기고 상태만 DELETED로 변경 (과거 주문 기록 보존)
    public void delete() {
        this.status = ProductStatus.DELETED;
    }

    public boolean isDeleted() {
        return this.status == ProductStatus.DELETED;
    }

    // 비공개 처리 (이미 비공개여도 그대로 성공 - 멱등)
    public void hide() {
        this.status = ProductStatus.HIDDEN;
    }

    // 공개 처리 (비공개 상품만 판매중으로, 품절 여부는 재고로 계산되므로 여기서 판단하지 않음)
    public void show() {
        if (this.status == ProductStatus.HIDDEN) {
            this.status = ProductStatus.ON_SALE;
        }
    }
}