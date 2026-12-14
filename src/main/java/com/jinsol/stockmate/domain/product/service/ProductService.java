package com.jinsol.stockmate.domain.product.service;

import com.jinsol.stockmate.domain.category.entity.Category;
import com.jinsol.stockmate.domain.category.repository.CategoryRepository;
import com.jinsol.stockmate.domain.inventory.entity.Inventory;
import com.jinsol.stockmate.domain.inventory.repository.InventoryRepository;
import com.jinsol.stockmate.domain.inventory.repository.InventoryRepository.ProductStockView;
import com.jinsol.stockmate.domain.product.dto.ProductCreateRequest;
import com.jinsol.stockmate.domain.product.dto.ProductResponse;
import com.jinsol.stockmate.domain.product.dto.ProductUpdateRequest;
import com.jinsol.stockmate.domain.product.entity.Product;
import com.jinsol.stockmate.domain.product.entity.ProductOption;
import com.jinsol.stockmate.domain.product.enums.OptionStatus;
import com.jinsol.stockmate.domain.product.enums.ProductStatus;
import com.jinsol.stockmate.domain.product.repository.ProductOptionRepository;
import com.jinsol.stockmate.domain.product.repository.ProductRepository;
import com.jinsol.stockmate.global.exception.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProductService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final InventoryRepository inventoryRepository;
    private final ProductOptionRepository productOptionRepository;

    //상품 등록
    @Transactional
    public ProductResponse createProduct(ProductCreateRequest request) {
        Category category = categoryRepository.findById(request.getCategoryId())
                .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 카테고리입니다."));

        Product product = Product.builder()
                .name(request.getName())
                .description(request.getDescription())
                .price(request.getPrice())
                .currency(request.getCurrency())
                .status(ProductStatus.ON_SALE)    // 품절은 재고(0)로 계산되므로 판매중으로 저장
                .category(category)
                .build();

        Product saveProduct = productRepository.save(product);

        // 기본 옵션 생성 (모든 상품은 옵션이 최소 1개)
        ProductOption defaultOption = productOptionRepository.save(ProductOption.builder()
                .product(saveProduct)
                .name(ProductOption.DEFAULT_NAME)
                .price(request.getPrice())
                .sortOrder(0)
                .build());

        // 재고는 옵션에 연결
        inventoryRepository.save(Inventory.builder()
                .option(defaultOption)
                .quantity(0)
                .build());

        return toResponse(saveProduct);
    }

    //상품 단건 조회
    public ProductResponse getProduct(Long productId,  boolean isAdmin){
        Product product = findActiveProduct(productId);
        if (!isAdmin && !product.getStatus().isVisibleToCustomer()) {
            throw new EntityNotFoundException("존재하지 않는 상품입니다.");
        }
        return  toResponse(product);
    }

    //상품 목록 조회 (ADMIN: 삭제 제외 전체, USER: 판매중만)
    public List<ProductResponse> getProducts(boolean isAdmin){
        List<Product> products = isAdmin
                ? productRepository.findByStatusNot(ProductStatus.DELETED)
                : productRepository.findByStatusIn(ProductStatus.customerVisible());
        return toResponses(products);
    }

    //상품 수정
    @Transactional
    public ProductResponse updateProduct(Long productId,  ProductUpdateRequest request) {
        Product product = findActiveProduct(productId);

        if (request.getName() != null) {
            product.changeName(request.getName());
        }
        if (request.getDescription() != null) {
            product.changeDescription(request.getDescription());
        }
        if (request.getPrice() != null) {
            product.changePrice(request.getPrice());
        }
        if (request.getCategoryId() != null) {
            Category category = categoryRepository.findById(request.getCategoryId())
                    .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 카테고리입니다."));
            product.changeCategory(category);
        }
        return toResponse(product);
    }

    //상품 삭제
    @Transactional
    public void deleteProduct(Long productId){
        Product product = findActiveProduct(productId);
        product.delete();       //상태만 deleted로 바꿈

    }

    //상품 비공개
    @Transactional
    public ProductResponse hideProduct(Long productId) {
        Product product = findActiveProduct(productId);
        product.hide();
        return  toResponse(product);
    }

    //상품 공개 (재고에 따라 판매중/품절)
    @Transactional
    public ProductResponse showProduct(Long productId) {
        Product product = findActiveProduct(productId);
        product.show();
        return toResponse(product);
    }


    // 상품조회 삭제된 상품은 존재하지 않는 것으로 취급 (404)
    private Product findActiveProduct(Long productId) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 상품입니다."));
        if (product.isDeleted()) {
            throw new EntityNotFoundException("존재하지 않는 상품입니다.");
        }
        return product;
    }

    // 상품 하나를 응답으로 (품절 여부 계산 포함)
    private ProductResponse toResponse(Product product) {
        return toResponses(List.of(product)).get(0);
    }

    // 상품 여러 개를 응답으로: 재고 합계를 한 번에 조회해서 품절 여부 계산
    private List<ProductResponse> toResponses(List<Product> products) {
        if (products.isEmpty()) {
            return List.of();
        }
        List<Long> productIds = products.stream().map(Product::getId).toList();
        Map<Long, Long> stockByProduct = inventoryRepository
                .sumQuantityByProductIds(productIds, OptionStatus.ACTIVE).stream()
                .collect(Collectors.toMap(ProductStockView::getProductId, ProductStockView::getTotalQuantity));

        return products.stream()
                .map(p -> new ProductResponse(p, stockByProduct.getOrDefault(p.getId(), 0L) > 0))
                .toList();
    }
}
