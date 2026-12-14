package com.jinsol.stockmate.domain.product.repository;

import com.jinsol.stockmate.domain.product.entity.ProductOption;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ProductOptionRepository extends JpaRepository<ProductOption, Long> {

    // [임시 다리] 주문이 아직 상품 id로 들어오므로, 상품의 첫 번째(기본) 옵션을 찾음. 3단계에서 제거 예정
    Optional<ProductOption> findFirstByProductIdOrderBySortOrderAsc(Long productId);
}