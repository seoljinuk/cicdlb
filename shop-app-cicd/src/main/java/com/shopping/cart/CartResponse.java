// shop-app/src/main/java/com/shopping/cart/CartResponse.java
package com.shopping.cart;

import java.util.List;

// 장바구니 전체를 React로 보내는 응답입니다.
public record CartResponse(
        List<CartItemResponse> items,   // 담은 상품 목록
        int orderableCount,             // 주문할 수 있는 상품의 종류 수
        long totalPrice) {              // 주문할 수 있는 상품의 합계 금액

    public static CartResponse from(Cart cart) {
        return new CartResponse(
                cart.getItems().stream().map(CartItemResponse::from).toList(),
                cart.getOrderableItems().size(),
                cart.getTotalPrice());
    }
}