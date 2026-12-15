package com.shopping.product;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.data.domain.Page;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import jakarta.persistence.EntityManager;

// spring_react_02_product 문서의 테스트 케이스(R : 저장과 조회, S : 목록과 검색, D : 상세)를 검사합니다.
// 다른 상품과 섞이지 않도록 이름에 ZZTEST를 붙여서 저장하고, 테스트가 끝나면 자동으로 취소(rollback)됩니다.
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ProductCaseTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private ProductService productService;

    @Autowired
    private EntityManager entityManager;

    private Product save(String name, String category, int price, int stock, ProductStatus status) {
        return productRepository.saveAndFlush(Product.create("ZZTEST " + name, category, price, stock,
                "설명 " + name, "/images/camping.svg", status));
    }

    private Page<Product> search(String category, String keyword, ProductSort sort, int page) {
        return productService.search(category, keyword, sort, page);
    }

    private List<String> names(Page<Product> page) {
        return page.map(Product::getName).getContent();
    }

    // ---------------- 저장과 조회 ----------------

    @Test
    @DisplayName("R01 저장한 상품을 다시 조회 (긴 설명 포함)")
    void saveAndFind() {
        String longText = "가".repeat(5000);
        Product saved = productRepository.saveAndFlush(Product.create("ZZTEST 긴 설명", "도서", 1000, 3,
                longText, null, ProductStatus.SALE));
        entityManager.clear();

        Product found = productRepository.findById(saved.getProductId()).orElseThrow();
        assertThat(found.getDescription()).isEqualTo(longText);
        assertThat(found.getImageUrl()).isNull();
        assertThat(found.getStatus()).isEqualTo(ProductStatus.SALE);
    }

    @ParameterizedTest(name = "R02 재고 {0}개이면 품절 {1}")
    @CsvSource({"0, true", "1, false"})
    void soldOut(int stock, boolean expected) {
        assertThat(save("품절", "가전", 1000, stock, ProductStatus.SALE).isSoldOut()).isEqualTo(expected);
    }

    // ---------------- 목록과 검색 (GET /api/products) ----------------

    @Test
    @DisplayName("S01 조건 없이 조회하면 최신 상품이 먼저 나옴")
    void latestFirst() {
        save("첫번째", "가전", 1000, 1, ProductStatus.SALE);
        save("두번째", "가전", 1000, 1, ProductStatus.SALE);
        assertThat(names(search("", "", ProductSort.LATEST, 1))).startsWith("ZZTEST 두번째", "ZZTEST 첫번째");
    }

    @Test
    @DisplayName("S02 카테고리로 조회")
    void byCategory() {
        save("의자", "캠핑", 1000, 1, ProductStatus.SALE);
        save("셔츠", "의류", 1000, 1, ProductStatus.SALE);
        assertThat(names(search("캠핑", "zztest", ProductSort.LATEST, 1))).containsExactly("ZZTEST 의자");
    }

    @ParameterizedTest(name = "{0} 검색어 [{1}] -> {2}건")
    @CsvSource({"S03, 파란 의자, 1", "S04, zztest, 2", "S05, '  의자  ', 2", "S06, 없는상품이름, 0"})
    void byKeyword(String no, String keyword, int expected) {
        save("파란 의자", "캠핑", 1000, 1, ProductStatus.SALE);
        save("빨간 의자", "캠핑", 1000, 1, ProductStatus.SALE);
        Page<Product> result = search("", keyword, ProductSort.LATEST, 1);
        assertThat(names(result).stream().filter(n -> n.startsWith("ZZTEST"))).hasSize(expected);
    }

    @ParameterizedTest(name = "S07 특수 문자 [{0}]를 일반 글자로 검색")
    @CsvSource({"100%", "a_b", "정말!"})
    void specialCharacters(String keyword) {
        save("할인 " + keyword, "식품", 1000, 1, ProductStatus.SALE);
        save("할인 100원 aXb 정말", "식품", 1000, 1, ProductStatus.SALE);
        assertThat(names(search("", keyword, ProductSort.LATEST, 1))).containsExactly("ZZTEST 할인 " + keyword);
    }

    @Test
    @DisplayName("S08 판매 중지 상품은 목록에 나오지 않음")
    void stopIsHidden() {
        save("판매 중", "가전", 1000, 1, ProductStatus.SALE);
        save("판매 중지", "가전", 1000, 1, ProductStatus.STOP);
        assertThat(names(search("", "zztest", ProductSort.LATEST, 1))).containsExactly("ZZTEST 판매 중");
    }

    @Test
    @DisplayName("S09 품절 상품은 soldOut이 true")
    void soldOutMark() throws Exception {
        save("품절 상품", "가전", 1000, 0, ProductStatus.SALE);
        mockMvc.perform(get("/api/products").param("keyword", "zztest"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].name").value("ZZTEST 품절 상품"))
                .andExpect(jsonPath("$.content[0].soldOut").value(true));
    }

    @ParameterizedTest(name = "{0} 정렬 {1}")
    @CsvSource({"S10, PRICE_ASC, ZZTEST 싼것, ZZTEST 비싼것", "S11, PRICE_DESC, ZZTEST 비싼것, ZZTEST 싼것"})
    void sortByPrice(String no, ProductSort sort, String first, String second) {
        save("비싼것", "가전", 9000, 1, ProductStatus.SALE);
        save("싼것", "가전", 1000, 1, ProductStatus.SALE);
        assertThat(names(search("", "zztest", sort, 1))).containsExactly(first, second);
    }

    @Test
    @DisplayName("S12, S13 13개를 저장하면 2페이지 (12개, 1개), 없는 페이지는 마지막 페이지")
    void paging() throws Exception {
        for (int i = 1; i <= 13; i++) {
            save("상품" + i, "도서", 1000, 1, ProductStatus.SALE);
        }
        mockMvc.perform(get("/api/products").param("keyword", "zztest").param("page", "1"))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.totalElements").value(13))
                .andExpect(jsonPath("$.content.length()").value(12));
        mockMvc.perform(get("/api/products").param("keyword", "zztest").param("page", "2"))
                .andExpect(jsonPath("$.content.length()").value(1));
        // 없는 페이지를 요청하면 마지막 페이지를 보냅니다.
        mockMvc.perform(get("/api/products").param("keyword", "zztest").param("page", "99"))
                .andExpect(jsonPath("$.page").value(2));
    }

    @ParameterizedTest(name = "{0} 잘못된 값 page={1}, sort={2} -> 1페이지")
    @CsvSource({"S14, 0, LATEST", "S15, -5, LATEST", "S16, 1, ABC", "S20, 2147483647, LATEST"})
    void wrongParameters(String no, String page, String sort) throws Exception {
        save("상품", "가전", 1000, 1, ProductStatus.SALE);
        mockMvc.perform(get("/api/products").param("keyword", "zztest").param("page", page).param("sort", sort))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(1));
    }

    @Test
    @DisplayName("S17 page에 글자를 넣으면 400")
    void pageIsText() throws Exception {
        mockMvc.perform(get("/api/products").param("page", "abc")).andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("S18 검색어에 스크립트를 넣으면 0건")
    void scriptKeyword() throws Exception {
        mockMvc.perform(get("/api/products").param("keyword", "<script>alert(1)</script>"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    @DisplayName("S19 검색어에 SQL을 넣어도 조건으로만 처리")
    void sqlKeyword() {
        save("상품", "가전", 1000, 1, ProductStatus.SALE);
        assertThat(search("", "' OR '1'='1", ProductSort.LATEST, 1).getContent()).isEmpty();
    }

    @Test
    @DisplayName("S21 로그인하지 않아도 목록을 볼 수 있음")
    void listWithoutLogin() throws Exception {
        mockMvc.perform(get("/api/products")).andExpect(status().isOk());
    }

    // ---------------- 상세 (GET /api/products/{productId}) ----------------

    @Test
    @DisplayName("D01 로그인하지 않아도 상세를 볼 수 있음 (가격, 재고, 설명)")
    void detail() throws Exception {
        Product product = save("캠핑 의자", "캠핑", 1234567, 20, ProductStatus.SALE);
        mockMvc.perform(get("/api/products/" + product.getProductId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("ZZTEST 캠핑 의자"))
                .andExpect(jsonPath("$.price").value(1234567))
                .andExpect(jsonPath("$.stock").value(20))
                .andExpect(jsonPath("$.description").value("설명 캠핑 의자"))
                .andExpect(jsonPath("$.soldOut").value(false));
    }

    @Test
    @DisplayName("D02 품절 상품은 soldOut이 true")
    void detailSoldOut() throws Exception {
        Product product = save("품절", "캠핑", 1000, 0, ProductStatus.SALE);
        mockMvc.perform(get("/api/products/" + product.getProductId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.soldOut").value(true));
    }

    @Test
    @DisplayName("D03 판매 중지 상품은 404")
    void detailStop() throws Exception {
        Product product = save("중지", "캠핑", 1000, 5, ProductStatus.STOP);
        mockMvc.perform(get("/api/products/" + product.getProductId()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("상품을 찾을 수 없습니다."));
    }

    @ParameterizedTest(name = "{0} 잘못된 상품 번호 {1} -> {2}")
    @CsvSource({"D04, 0, 404", "D05, -1, 404", "D06, abc, 400"})
    void detailWrongId(String no, String id, int expected) throws Exception {
        mockMvc.perform(get("/api/products/" + id)).andExpect(status().is(expected));
    }

    @Test
    @DisplayName("D07 상품 이름의 스크립트는 글자 그대로 보냄 (React가 글자로 출력)")
    void detailScript() throws Exception {
        Product product = save("<script>alert(1)</script>", "캠핑", 1000, 5, ProductStatus.SALE);
        mockMvc.perform(get("/api/products/" + product.getProductId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("ZZTEST <script>alert(1)</script>"));
    }

    @Test
    @DisplayName("D08 이미지가 없는 상품은 imageUrl이 null (React가 기본 이미지 표시)")
    void detailNoImage() throws Exception {
        Product product = productRepository.saveAndFlush(Product.create("ZZTEST 이미지 없음", "도서", 1000, 1,
                null, null, ProductStatus.SALE));
        mockMvc.perform(get("/api/products/" + product.getProductId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.imageUrl").value(nullValue()));
    }

    @Test
    @DisplayName("D09 로그인하지 않고 POST 요청을 보내면 401")
    void postNeedsLogin() throws Exception {
        mockMvc.perform(post("/api/products").with(csrf())).andExpect(status().isUnauthorized());
    }
}
