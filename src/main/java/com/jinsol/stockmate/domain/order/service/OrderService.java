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
import com.jinsol.stockmate.domain.product.entity.ProductOption;
import com.jinsol.stockmate.domain.product.enums.OptionStatus;
import com.jinsol.stockmate.domain.product.repository.ProductOptionRepository;
import com.jinsol.stockmate.domain.user.entity.User;
import com.jinsol.stockmate.domain.user.repository.UserRepository;
import com.jinsol.stockmate.global.exception.EntityNotFoundException;
import com.jinsol.stockmate.global.exception.InvalidRequestException;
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
    private final InventoryRepository inventoryRepository;
    private final UserRepository userRepository;
    private final ProductOptionRepository productOptionRepository;

    //주문 생성
    @Transactional
    public OrderResponse createOrder(String email, OrderCreateRequest request) {
        validateNoDuplicateOptions(request.getItems());   // 같은 옵션 중복이면 400 (가장 먼저, fail fast)

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 사용자입니다."));

        Order order = Order.builder()
                .user(user)
                .status(OrderStatus.PAID)
                .totalPrice(0)
                .currency("KRW")
                .build();

        // 락 대상(옵션의 재고 행) 기준으로 옵션 id 오름차순 정렬 → 데드락 방지
        List<OrderItemRequest> sortedItems = request.getItems().stream()
                .sorted(Comparator.comparing(OrderItemRequest::getOptionId))
                .toList();

        int totalPrice = 0;
        for (OrderItemRequest itemRequest : sortedItems) {
            // ① 옵션 조회 + ② 주문 가능 검사 (없거나 삭제된 옵션, 손님에게 안 보이는 상품 → 404)
            ProductOption option = productOptionRepository.findById(itemRequest.getOptionId())
                    .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 상품 옵션입니다."));
            validateOrderable(option);

            // ③ 재고 락 조회 후 차감 (부족하면 Inventory.decrease()가 409)
            Inventory inventory = inventoryRepository.findByOptionIdForUpdate(option.getId())
                    .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 재고입니다."));
            inventory.decrease(itemRequest.getQuantity());

            // ④ 주문 상품 생성 (상품명·옵션명·가격 스냅샷은 OrderItem 생성자가 옵션에서 복사)
            OrderItem orderItem = OrderItem.builder()
                    .option(option)
                    .quantity(itemRequest.getQuantity())
                    .build();

            order.addOrderItem(orderItem);
            totalPrice += orderItem.getTotalPrice();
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

        // 주문 생성과 같은 기준(옵션 id 오름차순)으로 락을 잡아 데드락 방지
        List<OrderItem> items = order.getOrderItems().stream()
                .sorted(Comparator.comparing(item -> item.getOption().getId()))
                .toList();

        // 주문 상품이 기억하는 그 옵션의 재고로 정확히 복구
        for (OrderItem item : items) {
            Inventory inventory = inventoryRepository.findByOptionIdForUpdate(item.getOption().getId())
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

    // 한 주문에 같은 옵션이 두 번 들어오면 400 (수량은 한 줄에 합쳐서 보내야 함)
    private void validateNoDuplicateOptions(List<OrderItemRequest> items) {
        long distinctCount = items.stream()
                .map(OrderItemRequest::getOptionId)
                .distinct()
                .count();       //items에서 중복제거한 개수
        if (distinctCount != items.size()) {        //items 개수랑 distinctCount가 다르면 중복
            throw new InvalidRequestException("같은 옵션을 한 주문에 중복해서 담을 수 없습니다.");        }
    }

    // 삭제된 옵션, 손님에게 보이지 않는 상품(비공개·삭제)은 404. 품절은 재고 차감에서 409로 막힘
    private void validateOrderable(ProductOption option) {
        if (option.getStatus() != OptionStatus.ACTIVE) {
            throw new EntityNotFoundException("존재하지 않는 상품 옵션입니다.");
        }
        if (!option.getProduct().getStatus().isVisibleToCustomer()) {
            throw new EntityNotFoundException("존재하지 않는 상품입니다.");
        }
    }
}