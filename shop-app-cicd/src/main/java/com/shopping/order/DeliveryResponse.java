package com.shopping.order;

import java.time.LocalDateTime;

// 주문 상세 화면에 보여 줄 배송 정보입니다.
public record DeliveryResponse(
        String status,          // READY 등
        String statusLabel,     // 배송 준비 등
        String courier,         // 발송하기 전에는 null
        String trackingNo,      // 발송하기 전에는 null
        LocalDateTime shippedAt,
        LocalDateTime deliveredAt) {

    public static DeliveryResponse from(Delivery delivery) {
        return new DeliveryResponse(
                delivery.getStatus().name(),
                delivery.getStatus().getLabel(),
                delivery.getCourier(),
                delivery.getTrackingNo(),
                delivery.getShippedAt(),
                delivery.getDeliveredAt());
    }
}
