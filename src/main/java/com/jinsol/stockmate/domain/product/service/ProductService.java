package com.jinsol.stockmate.domain.product.service;

import com.jinsol.stockmate.domain.category.entity.Category;
import com.jinsol.stockmate.domain.category.repository.CategoryRepository;
import com.jinsol.stockmate.domain.inventory.entity.Inventory;
import com.jinsol.stockmate.domain.inventory.repository.InventoryRepository;
import com.jinsol.stockmate.domain.inventory.repository.InventoryRepository.ProductSummaryView;
import com.jinsol.stockmate.domain.product.dto.OptionCreateRequest;
import com.jinsol.stockmate.domain.product.dto.ProductCreateRequest;
import com.jinsol.stockmate.domain.product.dto.ProductDetailResponse;
import com.jinsol.stockmate.domain.product.dto.ProductResponse;
import com.jinsol.stockmate.domain.product.dto.ProductUpdateRequest;
import com.jinsol.stockmate.domain.product.entity.Product;
import com.jinsol.stockmate.domain.product.entity.ProductOption;
import com.jinsol.stockmate.domain.product.enums.OptionStatus;
import com.jinsol.stockmate.domain.product.enums.ProductStatus;
import com.jinsol.stockmate.domain.product.repository.ProductOptionRepository;
import com.jinsol.stockmate.domain.product.repository.ProductRepository;
import com.jinsol.stockmate.global.exception.EntityNotFoundException;
import com.jinsol.stockmate.global.exception.InvalidRequestException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProductService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final InventoryRepository inventoryRepository;
    private final ProductOptionRepository productOptionRepository;

    //상품 등록 (옵션 목록을 함께 받아 옵션·재고까지 한 번에 생성)
    @Transactional
    public ProductDetailResponse createProduct(ProductCreateRequest request) {
        validateNoDuplicateOptionNames(request.getOptions());   // 같은 이름 옵션이면 400 (fail fast)

        Category category = categoryRepository.findById(request.getCategoryId())
                .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 카테고리입니다."));

        Product product = productRepository.save(Product.builder()
                .name(request.getName())
                .description(request.getDescription())
                .currency(request.getCurrency())
                .status(ProductStatus.ON_SALE)    // 품절은 재고(0)로 계산되므로 판매중으로 저장
                .category(category)
                .build());

        // 보낸 순서대로 옵션 생성 (정렬 순서 0, 1, 2...), 옵션마다 재고 0개로 시작
        List<OptionCreateRequest> optionRequests = request.getOptions();
        for (int i = 0; i < optionRequests.size(); i++) {
            OptionCreateRequest optionRequest = optionRequests.get(i);
            ProductOption option = productOptionRepository.save(ProductOption.builder()
                    .product(product)
                    .name(optionRequest.getName())
                    .price(optionRequest.getPrice())
                    .sortOrder(i)
                    .build());

            inventoryRepository.save(Inventory.builder()
                    .option(option)
                    .quantity(0)
                    .build());
        }

        return toDetailResponse(product);
    }

    //상품 단건 조회 (옵션 목록 포함)
    public ProductDetailResponse getProduct(Long productId, boolean isAdmin){
        Product product = findActiveProduct(productId);
        if (!isAdmin && !product.getStatus().isVisibleToCustomer()) {
            throw new EntityNotFoundException("존재하지 않는 상품입니다.");
        }
        return toDetailResponse(product);
    }

    //상품 목록 조회 (ADMIN: 삭제 제외 전체, USER: 판매중만)
    public List<ProductResponse> getProducts(boolean isAdmin){
        List<Product> products = isAdmin
                ? productRepository.findByStatusNot(ProductStatus.DELETED)
                : productRepository.findByStatusIn(ProductStatus.customerVisible());
        return toResponses(products);
    }

    //상품 수정 (공통 정보만, 가격·옵션은 옵션 API로)
    @Transactional
    public ProductDetailResponse updateProduct(Long productId, ProductUpdateRequest request) {
        Product product = findActiveProduct(productId);

        if (request.getName() != null) {
            product.changeName(request.getName());
        }
        if (request.getDescription() != null) {
            product.changeDescription(request.getDescription());
        }
        if (request.getCurrency() != null) {
            product.changeCurrency(request.getCurrency());
        }
        if (request.getCategoryId() != null) {
            Category category = categoryRepository.findById(request.getCategoryId())
                    .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 카테고리입니다."));
            product.changeCategory(category);
        }
        return toDetailResponse(product);
    }

    //상품 삭제
    @Transactional
    public void deleteProduct(Long productId){
        Product product = findActiveProduct(productId);
        product.delete();       //상태만 deleted로 바꿈
    }

    //상품 비공개
    @Transactional
    public ProductDetailResponse hideProduct(Long productId) {
        Product product = findActiveProduct(productId);
        product.hide();
        return toDetailResponse(product);
    }

    //상품 공개 (품절 여부는 응답에서 재고로 계산)
    @Transactional
    public ProductDetailResponse showProduct(Long productId) {
        Product product = findActiveProduct(productId);
        product.show();
        return toDetailResponse(product);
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

    // 한 요청 안에 같은 이름의 옵션이 있으면 400
    private void validateNoDuplicateOptionNames(List<OptionCreateRequest> options) {
        long distinctCount = options.stream()
                .map(OptionCreateRequest::getName)
                .distinct()
                .count();
        if (distinctCount != options.size()) {
            throw new InvalidRequestException("같은 이름의 옵션을 중복해서 등록할 수 없습니다.");
        }
    }

    // 상세 응답: 활성 옵션과 재고를 한 번에 조회 (fetch join)
    private ProductDetailResponse toDetailResponse(Product product) {
        List<Inventory> inventories = inventoryRepository
                .findWithOptionByProductId(product.getId(), OptionStatus.ACTIVE);
        return new ProductDetailResponse(product, inventories);
    }

    // 목록 응답: 상품별 재고 합계·최저가·최고가를 한 번의 쿼리로 조회 (N+1 방지)
    private List<ProductResponse> toResponses(List<Product> products) {
        if (products.isEmpty()) {
            return List.of();
        }
        List<Long> productIds = products.stream().map(Product::getId).toList();
        Map<Long, ProductSummaryView> summaryByProduct = inventoryRepository
                .summarizeByProductIds(productIds, OptionStatus.ACTIVE).stream()
                .collect(Collectors.toMap(ProductSummaryView::getProductId, Function.identity()));

        return products.stream()
                .map(p -> toResponse(p, summaryByProduct.get(p.getId())))
                .toList();
    }

    // 요약이 없으면(활성 옵션 없음) 재고 없음·가격 없음으로 처리
    private ProductResponse toResponse(Product product, ProductSummaryView summary) {
        if (summary == null) {
            return new ProductResponse(product, false, null, null);
        }
        boolean inStock = summary.getTotalQuantity() > 0;
        return new ProductResponse(product, inStock, summary.getMinPrice(), summary.getMaxPrice());
    }
}