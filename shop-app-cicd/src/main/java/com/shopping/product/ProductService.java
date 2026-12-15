package com.shopping.product;

import java.util.Locale;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.shopping.common.Paging;

import lombok.RequiredArgsConstructor;

// 상품과 관련된 업무를 처리합니다.
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProductService {

    public static final int PAGE_SIZE = 12;   // 한 페이지에 보여 줄 상품의 개수

    private final ProductRepository productRepository;

    // 상품 목록을 조회합니다. page는 1부터 시작합니다.
    public Page<Product> search(String category, String keyword, ProductSort sort, int page) {
        String categoryValue = emptyToNull(category);
        String keywordValue = toLikePattern(keyword);
        int pageIndex = Paging.toIndex(page);

        Page<Product> result = productRepository.search(categoryValue, keywordValue,
                PageRequest.of(pageIndex, PAGE_SIZE, sort.getSort()));

        // 마지막 페이지보다 큰 번호를 요청하면 마지막 페이지를 보여 줍니다.
        if (pageIndex > 0 && pageIndex >= result.getTotalPages()) {
            int lastIndex = Math.max(result.getTotalPages() - 1, 0);
            result = productRepository.search(categoryValue, keywordValue,
                    PageRequest.of(lastIndex, PAGE_SIZE, sort.getSort()));
        }
        return result;
    }

    // 판매 중인 상품 1개를 조회합니다. 없거나 판매 중지이면 ProductNotFoundException이 발생합니다.
    public Product getProduct(Long productId) {
        return productRepository.findByProductIdAndStatus(productId, ProductStatus.SALE)
                .orElseThrow(ProductNotFoundException::new);
    }

    private static String emptyToNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }

    // 검색어를 '%검색어%' 형식으로 바꿉니다.
    // 검색어에 들어 있는 %와 _는 특수한 의미가 있으므로 앞에 !를 붙여서 일반 글자로 처리합니다.
    private static String toLikePattern(String keyword) {
        String value = emptyToNull(keyword);
        if (value == null) {
            return null;
        }
        value = value.toLowerCase(Locale.ROOT)
                .replace("!", "!!").replace("%", "!%").replace("_", "!_");
        return "%" + value + "%";
    }
}
