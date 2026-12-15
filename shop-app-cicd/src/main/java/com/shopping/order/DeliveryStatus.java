package com.shopping.order;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

// 배송 상태입니다.
@Getter
@RequiredArgsConstructor
public enum DeliveryStatus {

    READY("배송 준비"),
    SHIPPING("배송 중"),
    DELIVERED("배송 완료"),
    CANCELED("배송 취소");

    private final String label;
}
