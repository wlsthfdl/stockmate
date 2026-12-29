package com.jinsol.stockmate.domain.product.repository;

import com.jinsol.stockmate.domain.product.entity.ProductOption;
import com.jinsol.stockmate.domain.product.enums.OptionStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductOptionRepository extends JpaRepository<ProductOption, Long> {

    // 같은 상품에 같은 이름의 활성 옵션이 있는지 (옵션 추가 시)
    boolean existsByProductIdAndNameAndStatus(Long productId, String name, OptionStatus status);

    // 자기 자신을 제외하고 같은 이름이 있는지 (옵션 이름 수정 시)
    boolean existsByProductIdAndNameAndStatusAndIdNot(Long productId, String name, OptionStatus status, Long optionId);

    // 상품의 활성 옵션 개수 (마지막 옵션 삭제 방지)
    long countByProductIdAndStatus(Long productId, OptionStatus status);

    // 상품의 가장 큰 정렬 순서 (새 옵션을 맨 뒤에 붙이기 위해). 옵션이 없으면 -1
    @Query("select coalesce(max(o.sortOrder), -1) from ProductOption o where o.product.id = :productId")
    int findMaxSortOrder(@Param("productId") Long productId);
}