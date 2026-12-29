package com.jinsol.stockmate.domain.product.service;

import com.jinsol.stockmate.domain.inventory.entity.Inventory;
import com.jinsol.stockmate.domain.inventory.repository.InventoryRepository;
import com.jinsol.stockmate.domain.product.dto.OptionCreateRequest;
import com.jinsol.stockmate.domain.product.dto.OptionUpdateRequest;
import com.jinsol.stockmate.domain.product.dto.ProductDetailResponse;
import com.jinsol.stockmate.domain.product.entity.Product;
import com.jinsol.stockmate.domain.product.entity.ProductOption;
import com.jinsol.stockmate.domain.product.enums.OptionStatus;
import com.jinsol.stockmate.domain.product.repository.ProductOptionRepository;
import com.jinsol.stockmate.domain.product.repository.ProductRepository;
import com.jinsol.stockmate.global.exception.EntityNotFoundException;
import com.jinsol.stockmate.global.exception.InvalidRequestException;
import com.jinsol.stockmate.global.exception.InvalidStateException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// 옵션 추가·수정·삭제 (관리자)
// 모든 메서드는 "상품 락"을 트랜잭션의 첫 조회로 잡아 같은 상품의 옵션 변경을 한 줄로 세움
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProductOptionService {

    private final ProductRepository productRepository;
    private final ProductOptionRepository productOptionRepository;
    private final InventoryRepository inventoryRepository;

    //옵션 추가 (맨 뒤에 붙이고 재고 0개로 시작)
    @Transactional
    public ProductDetailResponse addOption(Long productId, OptionCreateRequest request) {
        Product product = findActiveProductWithLock(productId);   // 반드시 첫 조회

        if (productOptionRepository.existsByProductIdAndNameAndStatus(
                productId, request.getName(), OptionStatus.ACTIVE)) {
            throw new InvalidRequestException("이미 같은 이름의 옵션이 있습니다.");
        }

        int nextSortOrder = productOptionRepository.findMaxSortOrder(productId) + 1;
        ProductOption option = productOptionRepository.save(ProductOption.builder()
                .product(product)
                .name(request.getName())
                .price(request.getPrice())
                .sortOrder(nextSortOrder)
                .build());

        inventoryRepository.save(Inventory.builder()
                .option(option)
                .quantity(0)
                .build());

        return toDetailResponse(product);
    }

    //옵션 수정 (보낸 값만 변경, 가격을 바꿔도 과거 주문은 스냅샷이라 그대로)
    @Transactional
    public ProductDetailResponse updateOption(Long productId, Long optionId, OptionUpdateRequest request) {
        Product product = findActiveProductWithLock(productId);   // 반드시 첫 조회
        ProductOption option = findActiveOptionOf(productId, optionId);

        if (request.getName() != null && productOptionRepository.existsByProductIdAndNameAndStatusAndIdNot(
                productId, request.getName(), OptionStatus.ACTIVE, optionId)) {
            throw new InvalidRequestException("이미 같은 이름의 옵션이 있습니다.");
        }

        option.update(request.getName(), request.getPrice());
        return toDetailResponse(product);
    }

    //옵션 삭제 (소프트 삭제, 마지막 활성 옵션은 삭제 불가)
    @Transactional
    public void deleteOption(Long productId, Long optionId) {
        findActiveProductWithLock(productId);                     // 반드시 첫 조회
        ProductOption option = findActiveOptionOf(productId, optionId);

        long activeCount = productOptionRepository.countByProductIdAndStatus(productId, OptionStatus.ACTIVE);
        if (activeCount <= 1) {
            throw new InvalidStateException("상품에는 판매 옵션이 최소 1개 있어야 합니다. 상품을 없애려면 상품 삭제를 이용하세요.");
        }

        option.delete();   // 남은 재고는 품절·가격 계산에서 자동으로 빠짐 (ACTIVE만 집계)
    }

    // 상품 조회 + 락. 삭제된 상품은 404
    private Product findActiveProductWithLock(Long productId) {
        Product product = productRepository.findWithLockById(productId)
                .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 상품입니다."));
        if (product.isDeleted()) {
            throw new EntityNotFoundException("존재하지 않는 상품입니다.");
        }
        return product;
    }

    // 이 상품의 활성 옵션만. 없거나, 삭제됐거나, 다른 상품의 옵션이면 404
    private ProductOption findActiveOptionOf(Long productId, Long optionId) {
        ProductOption option = productOptionRepository.findById(optionId)
                .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 상품 옵션입니다."));
        if (!option.isActive() || !option.getProduct().getId().equals(productId)) {
            throw new EntityNotFoundException("존재하지 않는 상품 옵션입니다.");
        }
        return option;
    }

    // 상세 응답 (활성 옵션 + 재고를 fetch join으로 한 번에)
    private ProductDetailResponse toDetailResponse(Product product) {
        return new ProductDetailResponse(product,
                inventoryRepository.findWithOptionByProductId(product.getId(), OptionStatus.ACTIVE));
    }
}