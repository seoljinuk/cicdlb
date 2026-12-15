// shop-app/src/main/java/com/shopping/cart/CartItemResponse.java
package com.shopping.cart;

import com.shopping.product.Product;

// 장바구니 화면에 보여 줄 상품 1개의 정보입니다.
public record CartItemResponse(
        Long cartItemId,
        Long productId,
        String name,
        int price,
        String imageUrl,
        int quantity,
        long totalPrice,     // 가격 × 수량
        boolean onSale,      // 판매 중인지 (false이면 상품 화면으로 가는 링크를 만들지 않음)
        int maxQuantity,     // 수량 입력 칸의 최댓값 (재고와 99 중 작은 값)
        String problem) {    // 주문할 수 없는 이유 (문제가 없으면 null)

    public static CartItemResponse from(CartItem item) {
        Product product = item.getProduct();
        return new CartItemResponse(
                item.getCartItemId(),
                product.getProductId(),
                product.getName(),
                product.getPrice(),
                product.getImageUrl(),
                item.getQuantity(),
                item.getTotalPrice(),
                item.isOnSale(),
                Math.min(product.getStock(), CartService.MAX_QUANTITY),
                item.getProblem());
    }
}