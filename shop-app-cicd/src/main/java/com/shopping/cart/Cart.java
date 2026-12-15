// shop-app/src/main/java/com/shopping/cart/Cart.java
package com.shopping.cart;

import java.util.List;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

// 회원의 장바구니 전체입니다. 테이블과 연결되지 않는 일반 클래스입니다.
@Getter
@RequiredArgsConstructor
public class Cart {

    private final List<CartItem> items;

    // 주문할 수 있는 상품들입니다.
    public List<CartItem> getOrderableItems() {
        return items.stream().filter(CartItem::isOrderable).toList();
    }

    // 주문할 수 있는 상품의 합계 금액입니다.
    public long getTotalPrice() {
        return getOrderableItems().stream().mapToLong(CartItem::getTotalPrice).sum();
    }
}