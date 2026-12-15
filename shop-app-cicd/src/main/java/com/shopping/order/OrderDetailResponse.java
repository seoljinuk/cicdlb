package com.shopping.order;

import java.time.LocalDateTime;
import java.util.List;

// 주문 상세 화면에 보여 줄 주문과 배송 정보입니다. 고객 화면과 관리자 화면에서 함께 사용합니다.
public record OrderDetailResponse(
        Long orderId,
        LocalDateTime orderDate,
        String status,
        String statusLabel,
        boolean cancelable,      // 고객이 취소할 수 있는지
        long totalPrice,
        String ordererName,      // 주문한 회원
        String ordererEmail,
        String receiverName,
        String receiverPhone,
        String zipcode,
        String address,
        List<OrderItemResponse> items,
        DeliveryResponse delivery) {

    public static OrderDetailResponse of(Order order, Delivery delivery) {
        return new OrderDetailResponse(
                order.getOrderId(),
                order.getOrderDate(),
                order.getStatus().name(),
                order.getStatus().getLabel(),
                order.getStatus().isCancelable(),
                order.getTotalPrice(),
                order.getMember().getName(),
                order.getMember().getEmail(),
                order.getReceiverName(),
                order.getReceiverPhone(),
                order.getZipcode(),
                order.getAddress(),
                order.getItems().stream().map(OrderItemResponse::from).toList(),
                DeliveryResponse.from(delivery));
    }
}
