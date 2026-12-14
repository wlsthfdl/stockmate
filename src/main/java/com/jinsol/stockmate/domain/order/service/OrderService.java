package com.jinsol.stockmate.domain.order.service;

import com.jinsol.stockmate.domain.inventory.entity.Inventory;
import com.jinsol.stockmate.domain.inventory.repository.InventoryRepository;
import com.jinsol.stockmate.domain.order.dto.OrderCreateRequest;
import com.jinsol.stockmate.domain.order.dto.OrderItemRequest;
import com.jinsol.stockmate.domain.order.dto.OrderResponse;
import com.jinsol.stockmate.domain.order.dto.OrderStatusUpdateRequest;
import com.jinsol.stockmate.domain.order.entity.Order;
import com.jinsol.stockmate.domain.order.entity.OrderItem;
import com.jinsol.stockmate.domain.order.enums.OrderStatus;
import com.jinsol.stockmate.domain.order.repository.OrderRepository;
import com.jinsol.stockmate.domain.product.entity.Product;
import com.jinsol.stockmate.domain.product.entity.ProductOption;
import com.jinsol.stockmate.domain.product.repository.ProductOptionRepository;
import com.jinsol.stockmate.domain.product.repository.ProductRepository;
import com.jinsol.stockmate.domain.user.entity.User;
import com.jinsol.stockmate.domain.user.repository.UserRepository;
import com.jinsol.stockmate.global.exception.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PagedModel;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class OrderService {

    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final InventoryRepository inventoryRepository;
    private final UserRepository userRepository;
    private final ProductOptionRepository productOptionRepository;

    //주문 생성
    @Transactional
    public OrderResponse createOrder(String email, OrderCreateRequest request) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 사용자입니다."));

        Order order = Order.builder()
                .user(user)
                .status(OrderStatus.PAID)
                .totalPrice(0)
                .currency("KRW")
                .build();

        int totalPrice = 0;
        List<OrderItemRequest> sortedItems = request.getItems().stream()
                .sorted(Comparator.comparing(OrderItemRequest::getProductId))
                .toList();

        for (OrderItemRequest itemRequest : sortedItems) {
            Product product = productRepository.findById(itemRequest.getProductId())
                    .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 상품입니다."));

            validateOrderable(product);

            // [임시 다리] 주문이 아직 상품 id로 들어오므로 기본 옵션을 사용 (3단계에서 옵션 id로 전환)
            ProductOption option = findDefaultOption(product.getId());

            // 재고 차감 (재고 부족 검증은 Inventory.decrease()가 처리 → 품절이면 409)
            Inventory inventory = inventoryRepository.findByOptionIdForUpdate(option.getId())
                    .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 재고입니다."));
            inventory.decrease(itemRequest.getQuantity());

            OrderItem orderItem = OrderItem.builder()
                    .product(product)
                    .quantity(itemRequest.getQuantity())
                    .price(option.getPrice())   // 가격은 옵션 가격 기준으로 스냅샷
                    .build();

            order.addOrderItem(orderItem);
            totalPrice += option.getPrice() * itemRequest.getQuantity();
        }
        order.changeTotalPrice(totalPrice);

        Order savedOrder = orderRepository.save(order);
        return new OrderResponse(savedOrder);
    }

    //주문 수정
    @Transactional
    public OrderResponse updateOrderStatus(Long orderId, OrderStatusUpdateRequest request) {
        Order order = orderRepository.findWithLockById(orderId)
                .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 주문입니다."));

        order.changeStatus(request.getStatus());   // 전이 규칙 검증은 엔티티가 처리

        return new OrderResponse(order);
    }

    //주문 취소
    @Transactional
    public OrderResponse cancelOrder(Long orderId, String email, boolean isAdmin) {
        Order order = orderRepository.findWithLockById(orderId)
                .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 주문입니다."));
        validateAccess(order, email, isAdmin);   // 상태 변경 전에 소유자 검사 (본인 외 404)

        order.cancel();   // 취소 가능 상태 검증 + 상태 변경 (불가하면 409)

        // 상품 id 오름차순으로 락을 잡아 데드락 방지
        List<OrderItem> items = order.getOrderItems().stream()
                .sorted(Comparator.comparing(item -> item.getProduct().getId()))
                .toList();

        for (OrderItem item : items) {
            // [임시 다리] 주문 상품이 아직 상품을 가리키므로 기본 옵션의 재고로 복구
            ProductOption option = findDefaultOption(item.getProduct().getId());
            Inventory inventory = inventoryRepository.findByOptionIdForUpdate(option.getId())
                    .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 재고입니다."));
            inventory.increase(item.getQuantity());
        }


        return new OrderResponse(order);
    }
    
    //주문 목록 조회
    public PagedModel<OrderResponse> getOrders(Pageable pageable) {
        Page<OrderResponse> page = orderRepository.findAll(pageable)
                .map(OrderResponse::new);
        return new PagedModel<>(page);
    }

    //내 주문 목록 조회
    public PagedModel<OrderResponse> getMyOrders(String email, Pageable pageable) {
        Page<OrderResponse> page = orderRepository.findByUserEmail(email, pageable)
                .map(OrderResponse::new);
        return new PagedModel<>(page);
    }

    //주문 1건 조회 (USER는 본인 주문만, ADMIN은 전체)
    public OrderResponse getOrder(Long orderId, String email, boolean isAdmin) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 주문입니다."));

        validateAccess(order, email, isAdmin);

        return new OrderResponse(order);
    }

    // 본인 주문이 아니면 존재 자체를 숨기기 위해 404와 같은 예외를 던짐
    private void validateAccess(Order order, String email, boolean isAdmin) {
        if (!isAdmin && !order.isOwnedBy(email)) {
            throw new EntityNotFoundException("존재하지 않는 주문입니다.");
        }
    }

    // 손님에게 보이지 않는 상품(비공개·삭제)은 404. 품절은 옵션 재고 차감에서 409로 막힘
    private void validateOrderable(Product product) {
        if (!product.getStatus().isVisibleToCustomer()) {
            throw new EntityNotFoundException("존재하지 않는 상품입니다.");
        }
    }

    // [임시 다리] 상품의 기본(첫 번째) 옵션
    private ProductOption findDefaultOption(Long productId) {
        return productOptionRepository
                .findFirstByProductIdOrderBySortOrderAsc(productId)
                .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 상품 옵션입니다."));
    }
}
