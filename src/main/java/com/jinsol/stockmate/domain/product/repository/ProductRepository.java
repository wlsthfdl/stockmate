package com.jinsol.stockmate.domain.product.repository;

import com.jinsol.stockmate.domain.product.entity.Product;
import com.jinsol.stockmate.domain.product.enums.ProductStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.util.List;
import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, Long> {

    //카테고리별 상품 조회
    java.util.List<Product> findByCategoryId(Long categoryId);

    //특정 상태를 제외하고 조회(삭제된 상품 제외)
    List<Product> findByStatusNot(ProductStatus status);

    // 지정한 상태들만 조회 (USER용 목록)
    List<Product> findByStatusIn(List<ProductStatus> statuses);

    // 상품 행 락 (같은 상품의 옵션 추가·수정·삭제를 한 줄로 세우기 위해)
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Product> findWithLockById(Long productId);
}
