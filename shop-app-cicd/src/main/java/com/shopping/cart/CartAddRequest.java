// shop-app/src/main/java/com/shopping/cart/CartAddRequest.java
package com.shopping.cart;

import jakarta.validation.constraints.NotNull;

// 장바구니 담기 요청입니다. 예 : {"productId": 1, "quantity": 2}
// 회원 번호는 받지 않습니다. 로그인 정보에서 꺼내어 사용합니다.
public record CartAddRequest(
        @NotNull(message = "상품 번호가 없습니다.") Long productId,
        @NotNull(message = "수량을 입력해 주세요.") Integer quantity) {
}