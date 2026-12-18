package com.jinsol.stockmate.domain.order.entity;

import com.jinsol.stockmate.domain.product.entity.ProductOption;
import com.jinsol.stockmate.global.common.BaseEntity;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "order_items")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class OrderItem extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    // 어떤 옵션을 샀는지 (취소 시 재고 복구 대상)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "option_id", nullable = false)
    private ProductOption option;

    // 주문 당시 상품명 (스냅샷)
    @Column(name = "product_name", nullable = false, length = 100)
    private String productName;

    // 주문 당시 옵션명 (스냅샷)
    @Column(name = "option_name", nullable = false, length = 100)
    private String optionName;

    //수량
    @Column(nullable = false)
    private int quantity;

    // 주문 당시 옵션 가격 (스냅샷)
    @Column(nullable = false)
    private int price;

    // 스냅샷은 생성자에서 옵션으로부터 직접 복사 (호출하는 쪽이 빠뜨리거나 다른 값을 넣을 수 없게)
    @Builder
    public OrderItem(ProductOption option, int quantity) {
        this.option = option;
        this.productName = option.getProduct().getName();
        this.optionName = option.getName();
        this.price = option.getPrice();
        this.quantity = quantity;
    }

    // 이 주문 상품의 금액 (가격 x 수량)
    public int getTotalPrice() {
        return price * quantity;
    }

    //연관관계 편의 메서드 (Order쪽에서만 호출되도록 설계)
    void assignOrder(Order order){
        this.order = order;
    }
}