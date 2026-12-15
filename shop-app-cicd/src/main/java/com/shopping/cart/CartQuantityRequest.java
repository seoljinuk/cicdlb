// shop-app/src/main/java/com/shopping/cart/CartQuantityRequest.java
package com.shopping.cart;

import jakarta.validation.constraints.NotNull;

// 수량 변경 요청입니다. 예 : {"quantity": 3}
public record CartQuantityRequest(
        @NotNull(message = "수량을 입력해 주세요.") Integer quantity) {
}