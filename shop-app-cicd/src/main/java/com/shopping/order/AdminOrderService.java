package com.shopping.order;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.shopping.common.Paging;

import lombok.RequiredArgsConstructor;

// 관리자의 주문과 배송 업무를 처리합니다.
@Service
@RequiredArgsConstructor
@Transactional
public class AdminOrderService {

    public static final int PAGE_SIZE = 20;   // 한 페이지에 보여 줄 주문의 개수

    private final OrderRepository orderRepository;
    private final DeliveryRepository deliveryRepository;

    // 모든 회원의 주문 목록을 최신순으로 조회합니다. status가 null이면 모든 상태를 조회합니다.
    @Transactional(readOnly = true)
    public Page<OrderSummary> getOrders(OrderStatus status, int page) {
        PageRequest request = PageRequest.of(Paging.toIndex(page), PAGE_SIZE, Sort.by("orderId").descending());
        Page<OrderSummary> result = orderRepository.findForAdmin(status, request).map(OrderSummary::from);

        // 마지막 페이지보다 큰 번호를 요청하면 마지막 페이지를 보여 줍니다.
        if (request.getPageNumber() > 0 && request.getPageNumber() >= result.getTotalPages()) {
            int lastIndex = Math.max(result.getTotalPages() - 1, 0);
            result = orderRepository.findForAdmin(status, PageRequest.of(lastIndex, PAGE_SIZE, request.getSort())).map(OrderSummary::from);
        }
        return result;
    }

    // 주문 1건을 조회합니다. 모든 회원의 주문을 볼 수 있습니다.
    @Transactional(readOnly = true)
    public OrderDetailResponse getOrder(Long orderId) {
        Order order = orderRepository.findDetail(orderId).orElseThrow(OrderNotFoundException::new);
        return OrderDetailResponse.of(order, findDelivery(orderId));
    }

    // 상품 준비 시작 : 결제 완료 -> 상품 준비 중
    public OrderDetailResponse prepare(Long orderId) {
        Order order = findForUpdate(orderId);
        order.prepare();
        return OrderDetailResponse.of(order, findDelivery(orderId));
    }

    // 발송 : 상품 준비 중 -> 배송 중 (택배사, 운송장 번호 저장)
    public OrderDetailResponse ship(Long orderId, ShipRequest request) {
        Order order = findForUpdate(orderId);
        order.ship();
        if (deliveryRepository.existsByTrackingNo(request.trackingNo())) {
            throw new OrderException("이미 사용한 운송장 번호입니다.");
        }
        Delivery delivery = findDelivery(orderId);
        delivery.ship(request.courier().trim(), request.trackingNo());
        return OrderDetailResponse.of(order, delivery);
    }

    // 배송 완료 : 배송 중 -> 배송 완료
    public OrderDetailResponse deliver(Long orderId) {
        Order order = findForUpdate(orderId);
        order.deliver();
        Delivery delivery = findDelivery(orderId);
        delivery.deliver();
        return OrderDetailResponse.of(order, delivery);
    }

    private Order findForUpdate(Long orderId) {
        return orderRepository.findForUpdate(orderId).orElseThrow(OrderNotFoundException::new);
    }

    private Delivery findDelivery(Long orderId) {
        return deliveryRepository.findByOrderOrderId(orderId).orElseThrow(OrderNotFoundException::new);
    }
}
