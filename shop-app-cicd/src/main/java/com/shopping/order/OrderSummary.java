package com.shopping.order;

import java.time.LocalDateTime;

// 주문 목록 화면에 보여 줄 주문 1건의 정보입니다.
public record OrderSummary(
        Long orderId,
        LocalDateTime orderDate,
        String status,          // PAID 등
        String statusLabel,     // 결제 완료 등
        long totalPrice,
        String title,           // 예 : 접이식 캠핑 의자 외 1종류
        String ordererName) {   // 주문한 회원의 이름 (관리자 화면에서 사용)

    public static OrderSummary from(Order order) {
        return new OrderSummary(
                order.getOrderId(),
                order.getOrderDate(),
                order.getStatus().name(),
                order.getStatus().getLabel(),
                order.getTotalPrice(),
                makeTitle(order),
                order.getMember().getName());
    }

    private static String makeTitle(Order order) {
        String first = order.getItems().getFirst().getProduct().getName();
        int others = order.getItems().size() - 1;
        return others == 0 ? first : first + " 외 " + others + "종류";
    }
}
