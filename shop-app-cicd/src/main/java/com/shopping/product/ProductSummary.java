package com.shopping.product;

// 상품 목록 화면에 보여 줄 상품 정보입니다. 긴 설명은 넣지 않습니다.
public record ProductSummary(
        Long productId,
        String name,
        String category,
        int price,
        String imageUrl,
        boolean soldOut) {

    public static ProductSummary from(Product product) {
        return new ProductSummary(
                product.getProductId(),
                product.getName(),
                product.getCategory(),
                product.getPrice(),
                product.getImageUrl(),
                product.isSoldOut());
    }
}
