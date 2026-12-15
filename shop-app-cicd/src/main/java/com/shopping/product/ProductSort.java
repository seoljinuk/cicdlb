package com.shopping.product;

import org.springframework.data.domain.Sort;

import lombok.Getter;

// 상품 목록의 정렬 방법입니다.
@Getter
public enum ProductSort {

    LATEST("최신순", Sort.by(Sort.Direction.DESC, "productId")),
    PRICE_ASC("낮은 가격순", Sort.by(Sort.Direction.ASC, "price").and(Sort.by(Sort.Direction.DESC, "productId"))),
    PRICE_DESC("높은 가격순", Sort.by(Sort.Direction.DESC, "price").and(Sort.by(Sort.Direction.DESC, "productId")));

    private final String label;
    private final Sort sort;

    ProductSort(String label, Sort sort) {
        this.label = label;
        this.sort = sort;
    }

    // 잘못된 값이 들어오면 최신순으로 처리합니다.
    public static ProductSort of(String value) {
        for (ProductSort item : values()) {
            if (item.name().equalsIgnoreCase(value)) {
                return item;
            }
        }
        return LATEST;
    }
}
