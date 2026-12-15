package com.shopping.product;

import java.time.LocalDateTime;
import java.util.List;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

// products 테이블과 연결되는 클래스입니다.
@Entity
@Table(name = "products")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Product {

    // 쇼핑몰에서 사용하는 카테고리 목록입니다.
    public static final List<String> CATEGORIES = List.of("가전", "캠핑", "의류", "식품", "도서");

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long productId;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(nullable = false, length = 50)
    private String category;

    @Column(nullable = false)
    private int price;

    @Column(nullable = false)
    private int stock;

    // 긴 글이므로 CLOB 타입에 저장합니다.
    @Lob
    private String description;

    @Column(length = 300)
    private String imageUrl;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ProductStatus status;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    // 새로운 상품을 만듭니다.
    public static Product create(String name, String category, int price, int stock,
                                 String description, String imageUrl, ProductStatus status) {
        Product product = new Product();
        product.name = name;
        product.category = category;
        product.price = price;
        product.stock = stock;
        product.description = description;
        product.imageUrl = imageUrl;
        product.status = status;
        product.createdAt = LocalDateTime.now().withNano(0);
        return product;
    }

    // 재고가 없으면 품절입니다.
    public boolean isSoldOut() {
        return stock <= 0;
    }
}
