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

    // 상품별 재고 합계를 한 번의 쿼리로 (상품 목록에서 상품마다 조회하면 N+1이 되므로)
    /*
    *   SELECT o.product_id, SUM(i.quantity)
        FROM inventories i
        JOIN product_options o ON i.option_id = o.id
        WHERE o.product_id IN (1, 2, 3) AND o.status = 'ACTIVE'
        GROUP BY o.product_id;
    * */
    @Query("""
            select o.product.id as productId, sum(i.quantity) as totalQuantity
            from Inventory i join i.option o
            where o.product.id in :productIds and o.status = :status
            group by o.product.id
            """)
    List<ProductStockView> sumQuantityByProductIds(@Param("productIds") Collection<Long> productIds,
                                                   @Param("status") OptionStatus status);

    // 위 쿼리 결과를 담는 모양 (인터페이스만 선언하면 Spring Data가 채워 줌)
    interface ProductStockView {
        Long getProductId();
        Long getTotalQuantity();
    }
}