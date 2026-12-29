package com.jinsol.stockmate.domain.product.entity;

import com.jinsol.stockmate.domain.product.enums.OptionStatus;
import com.jinsol.stockmate.global.common.BaseEntity;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.UUID;

/*
Table product_options {
  id bigint [pk]
  product_id bigint [ref: > products.id]
  name varchar(100)      // "정국 / A버전", 단품은 "기본"
  sku varchar(30) [unique]
  price int              // 옵션별 가격
  status enum
  sort_order int         // 화면 표시 순서
}
*/
@Entity
@Table(name = "product_options")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ProductOption extends BaseEntity {

    public static final String DEFAULT_NAME = "기본";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false, unique = true, length = 30)
    private String sku;

    @Column(nullable = false)
    private int price;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OptionStatus status;

    @Column(nullable = false)
    private int sortOrder;

    @Builder
    public ProductOption(Product product, String name, int price, int sortOrder) {
        this.product = product;
        this.name = name;
        this.price = price;
        this.sortOrder = sortOrder;
        this.sku = generateSku();
        this.status = OptionStatus.ACTIVE;
    }

    // 옵션 수정 (null이면 그 값은 바꾸지 않음 = 부분 수정)
    public void update(String name, Integer price) {
        if (name != null) {
            this.name = name;
        }
        if (price != null) {
            this.price = price;
        }
    }

    // 소프트 삭제 (과거 주문 상품이 이 옵션을 가리키므로 행은 남김)
    public void delete() {
        this.status = OptionStatus.DELETED;
    }

    public boolean isActive() {
        return this.status == OptionStatus.ACTIVE;
    }

    // SKU 자동 생성: "SM-" + 무작위 8자리 (예: SM-3F9A1C02)
    private static String generateSku() {
        return "SM-" + UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase();
    }

}
