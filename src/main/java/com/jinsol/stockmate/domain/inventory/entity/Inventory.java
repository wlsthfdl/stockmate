package com.jinsol.stockmate.domain.inventory.entity;

import com.jinsol.stockmate.domain.product.entity.ProductOption;
import com.jinsol.stockmate.global.common.BaseEntity;
import com.jinsol.stockmate.global.exception.InsufficientStockException;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/*
Table inventories {
  id bigint [pk]
  option_id bigint [ref: - product_options.id, unique]   // 옵션 하나에 재고 하나
  quantity int
}
*/
@Entity
@Table(name = "inventories")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Inventory extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "option_id", nullable = false, unique = true)
    private ProductOption option;

    @Column(nullable = false)
    private int quantity;

    @Builder
    public Inventory(ProductOption option, int quantity) {
        this.option = option;
        this.quantity = quantity;
    }

    public void increase(int amount) {
        this.quantity += amount;
    }

    public void decrease(int amount) {
        if (this.quantity < amount) {
            throw new InsufficientStockException("재고가 부족합니다.");
        }
        this.quantity -= amount;
    }
}