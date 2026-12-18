package com.jinsol.stockmate.domain.product.repository;

import com.jinsol.stockmate.domain.product.entity.ProductOption;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductOptionRepository extends JpaRepository<ProductOption, Long> {
}