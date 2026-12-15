package com.shopping.order;

import com.shopping.product.Product;

// 주문 상세 화면에 보여 줄 주문 상품 1종류의 정보입니다.
public record OrderItemResponse(
        Long productId,
        String name,         // 상품의 현재 이름
        String imageUrl,
        int price,           // 주문 당시의 가격
        int quantity,
        long totalPrice) {

    public static OrderItemResponse from(OrderItem item) {
        Product product = item.getProduct();
        return new OrderItemResponse(
                product.getProductId(),
                product.getName(),
                product.getImageUrl(),
                item.getPrice(),
                item.getQuantity(),
                item.getTotalPrice());
    }
}
