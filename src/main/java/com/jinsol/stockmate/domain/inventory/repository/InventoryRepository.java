package com.jinsol.stockmate.domain.inventory.repository;

import com.jinsol.stockmate.domain.inventory.entity.Inventory;
import com.jinsol.stockmate.domain.product.enums.OptionStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface InventoryRepository extends JpaRepository<Inventory, Long> {

    Optional<Inventory> findByOptionId(Long optionId);

    // 옵션 id로 조회 + 재고 행 락 (주문 생성·취소용)
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select i from Inventory i where i.option.id = :optionId")
    Optional<Inventory> findByOptionIdForUpdate(@Param("optionId") Long optionId);

    // 재고 id로 조회 + 재고 행 락 (관리자 입고·출고용)
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Inventory> findWithLockById(Long inventoryId);

    // [목록용] 상품별 재고 합계 + 최저가를 한 번의 쿼리로 (N+1 방지)
    @Query("""
            select o.product.id as productId,
                   sum(i.quantity) as totalQuantity,
                   min(o.price) as minPrice,
                   max(o.price) as maxPrice
            from Inventory i join i.option o
            where o.product.id in :productIds and o.status = :status
            group by o.product.id
            """)
    List<ProductSummaryView> summarizeByProductIds(@Param("productIds") Collection<Long> productIds,
                                                   @Param("status") OptionStatus status);

    // [상세용] 한 상품의 옵션과 재고를 한 번에 (옵션을 fetch join으로 같이 가져옴)
    @Query("""
            select i from Inventory i join fetch i.option o
            where o.product.id = :productId and o.status = :status
            order by o.sortOrder asc, o.id asc
            """)
    List<Inventory> findWithOptionByProductId(@Param("productId") Long productId,
                                              @Param("status") OptionStatus status);

    // 목록용 쿼리 결과 모양
    interface ProductSummaryView {
        Long getProductId();
        Long getTotalQuantity();
        Integer getMinPrice();
        Integer getMaxPrice();
    }
}