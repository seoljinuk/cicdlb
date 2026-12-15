package com.shopping.product;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.shopping.common.PageResponse;

import lombok.RequiredArgsConstructor;

// 상품 목록과 상세 데이터를 JSON으로 보냅니다.
@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;

    // 상품 목록 : GET /api/products?category=캠핑&keyword=의자&sort=PRICE_ASC&page=1
    @GetMapping
    public PageResponse<ProductSummary> list(@RequestParam(defaultValue = "") String category,
                                             @RequestParam(defaultValue = "") String keyword,
                                             @RequestParam(defaultValue = "LATEST") String sort,
                                             @RequestParam(defaultValue = "1") int page) {
        ProductSort productSort = ProductSort.of(sort);
        return PageResponse.of(
                productService.search(category, keyword, productSort, page),
                ProductSummary::from);
    }

    // 상품 상세 : GET /api/products/{productId}
    @GetMapping("/{productId}")
    public ProductDetail detail(@PathVariable Long productId) {
        return ProductDetail.from(productService.getProduct(productId));
    }

    // 상품이 없으면 404와 안내 문구를 JSON으로 보냅니다.
    @ExceptionHandler(ProductNotFoundException.class)
    public ResponseEntity<Map<String, String>> notFound(ProductNotFoundException e) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", e.getMessage()));
    }
}
