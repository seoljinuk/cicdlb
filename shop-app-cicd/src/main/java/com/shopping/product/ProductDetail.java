package com.shopping.product;

// 상품 상세 화면에 보여 줄 상품 정보입니다. 설명과 재고를 포함합니다.
public record ProductDetail(
        Long productId,
        String name,
        String category,
        int price,
        int stock,
        String description,
        String imageUrl,
        boolean soldOut) {

    public static ProductDetail from(Product product) {
        return new ProductDetail(
                product.getProductId(),
                product.getName(),
                product.getCategory(),
                product.getPrice(),
                product.getStock(),
                product.getDescription(),
                product.getImageUrl(),
                product.isSoldOut());
    }
}
