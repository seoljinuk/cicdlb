package com.shopping.order;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

// 주문 상태입니다. 데이터베이스에는 영어 코드(PAID 등)로 저장합니다.
@Getter
@RequiredArgsConstructor
public enum OrderStatus {

    PAID("결제 완료"),
    PREPARING("상품 준비 중"),
    SHIPPING("배송 중"),
    DELIVERED("배송 완료"),
    CANCELED("취소됨");

    private final String label;   // 화면에 보여 줄 글자

    // 상품을 보내기 전에만 취소할 수 있습니다.
    public boolean isCancelable() {
        return this == PAID || this == PREPARING;
    }
}
