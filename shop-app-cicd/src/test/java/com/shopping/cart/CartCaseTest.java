package com.shopping.cart;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import com.shopping.member.LoginMember;
import com.shopping.member.Member;
import com.shopping.member.MemberRepository;
import com.shopping.product.Product;
import com.shopping.product.ProductRepository;
import com.shopping.product.ProductStatus;

import jakarta.persistence.EntityManager;

// spring_react_03_cart 문서의 테스트 케이스(C : 담기, Q : 수량 변경과 삭제, T : 조회와 합계, P : 로그인과 권한)를 검사합니다.
// 테스트용 회원 2명과 상품을 저장하고, 테스트가 끝나면 자동으로 취소(rollback)됩니다.
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class CartCaseTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private MemberRepository memberRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private CartItemRepository cartItemRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private CartService cartService;

    private LoginMember me;
    private LoginMember other;

    @BeforeEach
    void setUp() {
        me = saveMember("cart-test@example.com");
        other = saveMember("cart-other@example.com");
    }

    private LoginMember saveMember(String email) {
        return new LoginMember(memberRepository.saveAndFlush(
                Member.createUser(email, passwordEncoder.encode("test-pass-1234"), "홍길동", null)));
    }

    private Long saveProduct(String name, int price, int stock) {
        return productRepository.saveAndFlush(Product.create("ZZTEST " + name, "캠핑", price, stock,
                "설명", null, ProductStatus.SALE)).getProductId();
    }

    // POST /api/cart/items : JSON 본문을 그대로 보냅니다. (글자, 빈 값도 보낼 수 있도록 문자열로 만듭니다.)
    private ResultActions add(LoginMember member, Object productId, String quantity) throws Exception {
        String json = "{\"productId\": " + productId + ", \"quantity\": " + quantity + "}";
        return mockMvc.perform(post("/api/cart/items").with(user(member)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(json));
    }

    // PATCH /api/cart/items/{cartItemId}
    private ResultActions change(LoginMember member, Object cartItemId, String quantity) throws Exception {
        return mockMvc.perform(patch("/api/cart/items/" + cartItemId).with(user(member)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("{\"quantity\": " + quantity + "}"));
    }

    // DELETE /api/cart/items/{cartItemId}
    private ResultActions remove(LoginMember member, Object cartItemId) throws Exception {
        return mockMvc.perform(delete("/api/cart/items/" + cartItemId).with(user(member)).with(csrf()));
    }

    // GET /api/cart
    private ResultActions view(LoginMember member) throws Exception {
        sync();
        return mockMvc.perform(get("/api/cart").with(user(member))).andExpect(status().isOk());
    }

    // 변경한 내용을 데이터베이스에 보내고, 다음 조회는 데이터베이스에서 다시 읽도록 합니다.
    private void sync() {
        entityManager.flush();
        entityManager.clear();
    }

    private List<CartItem> items(LoginMember member) {
        sync();
        return cartItemRepository.findCart(member.getMemberId());
    }

    // 상품을 담고 장바구니 번호를 돌려줍니다.
    private Long addItem(LoginMember member, Long productId, int quantity) {
        cartService.add(member.getMemberId(), productId, quantity);
        sync();
        return cartItemRepository.findByMemberMemberIdAndProductProductId(member.getMemberId(), productId)
                .orElseThrow().getCartItemId();
    }

    // 상품의 가격, 재고, 판매 상태를 바꿉니다.
    private void updateProduct(Long productId, int price, int stock, ProductStatus status) {
        sync();
        entityManager.createQuery("""
                update Product p set p.price = :price, p.stock = :stock, p.status = :status
                where p.productId = :id""")
                .setParameter("price", price).setParameter("stock", stock)
                .setParameter("status", status).setParameter("id", productId)
                .executeUpdate();
        entityManager.clear();
    }

    // ---------------- 담기 (POST /api/cart/items) ----------------

    @Test
    @DisplayName("C01 상품을 담으면 201과 안내 문구")
    void addNew() throws Exception {
        Long productId = saveProduct("의자", 39000, 20);
        add(me, productId, "2").andExpect(status().isCreated())
                .andExpect(jsonPath("$.message").value("장바구니에 담았습니다."));
        assertThat(items(me)).singleElement().extracting(CartItem::getQuantity).isEqualTo(2);
    }

    @Test
    @DisplayName("C02 같은 상품을 다시 담으면 수량만 증가")
    void addSameProduct() throws Exception {
        Long productId = saveProduct("의자", 39000, 20);
        add(me, productId, "2").andExpect(status().isCreated());
        add(me, productId, "3").andExpect(status().isCreated());
        assertThat(items(me)).singleElement().extracting(CartItem::getQuantity).isEqualTo(5);
    }

    @Test
    @DisplayName("C03 다른 상품을 담으면 2행")
    void addOtherProduct() throws Exception {
        add(me, saveProduct("의자", 39000, 20), "1").andExpect(status().isCreated());
        add(me, saveProduct("텐트", 99000, 5), "1").andExpect(status().isCreated());
        assertThat(items(me)).hasSize(2);
    }

    @ParameterizedTest(name = "{0} 재고 {1}개, 수량 {2} -> {3}")
    @CsvSource({
            "C04, 20, 1, 201",
            "C05, 20, 20, 201",
            "C06, 20, 21, 400",
            "C07, 20, 0, 400",
            "C08, 20, -1, 400",
            "C09, 20, 2147483647, 400",
            "C10, 200, 99, 201",
            "C11, 200, 100, 400"})
    void quantityBoundary(String no, int stock, String quantity, int expected) throws Exception {
        add(me, saveProduct("경계값", 1000, stock), quantity).andExpect(status().is(expected));
    }

    @Test
    @DisplayName("C06 재고보다 많으면 현재 재고를 알려 줌")
    void stockMessage() throws Exception {
        add(me, saveProduct("의자", 39000, 20), "21").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("재고가 부족합니다. 현재 재고는 20개입니다."));
    }

    @Test
    @DisplayName("C12 담은 수량과 합하여 재고를 넘으면 400, 수량 유지")
    void stockWithAlready() throws Exception {
        Long productId = saveProduct("의자", 39000, 5);
        addItem(me, productId, 4);
        add(me, productId, "2").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("재고가 부족합니다. 현재 재고는 5개입니다. (이미 4개를 담았습니다.)"));
        assertThat(items(me)).singleElement().extracting(CartItem::getQuantity).isEqualTo(4);
    }

    @Test
    @DisplayName("C13 담은 수량과 합하여 int 범위를 넘어도 오류 안내, 수량 유지")
    void intOverflow() throws Exception {
        Long productId = saveProduct("의자", 39000, 20);
        addItem(me, productId, 4);
        add(me, productId, "2147483647").andExpect(status().isBadRequest());
        assertThat(items(me)).singleElement().extracting(CartItem::getQuantity).isEqualTo(4);
    }

    @Test
    @DisplayName("C14 품절 상품은 담을 수 없음")
    void soldOut() throws Exception {
        add(me, saveProduct("품절", 1000, 0), "1").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("품절된 상품입니다."));
    }

    @Test
    @DisplayName("C15 판매 중지 상품은 404")
    void stopProduct() throws Exception {
        Long productId = saveProduct("중지", 1000, 5);
        updateProduct(productId, 1000, 5, ProductStatus.STOP);
        add(me, productId, "1").andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("상품을 찾을 수 없습니다."));
    }

    @Test
    @DisplayName("C16 없는 상품 번호는 404")
    void noProduct() throws Exception {
        add(me, 0, "1").andExpect(status().isNotFound());
    }

    @ParameterizedTest(name = "{0} 상품 번호 {1}, 수량 {2} -> 400")
    @CsvSource(value = {"C17 | \"abc\" | 1", "C18 | 1 | \"abc\""}, delimiter = '|')
    void wrongValue(String no, String productId, String quantity) throws Exception {
        add(me, productId, quantity).andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("C19 수량이 비어 있으면 안내 문구")
    void emptyQuantity() throws Exception {
        add(me, saveProduct("의자", 1000, 5), "null").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("수량을 입력해 주세요."));
    }

    @Test
    @DisplayName("C20 중복 저장 오류가 발생하면 409와 안내 문구")
    void duplicateError() {
        // 동시에 두 번 누르는 상황은 만들기 어려우므로, 오류가 발생하는 가짜 Service(mock)로 Controller를 직접 호출합니다.
        CartService failService = mock(CartService.class);
        doThrow(new DataIntegrityViolationException("중복"))
                .when(failService).add(any(), any(), anyInt());

        ResponseEntity<Map<String, String>> response =
                new CartController(failService).add(me, new CartAddRequest(1L, 1));
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody()).containsEntry("message", "장바구니에 담지 못했습니다. 다시 시도해 주세요.");
    }

    // ---------------- 수량 변경과 삭제 (PATCH, DELETE /api/cart/items/{cartItemId}) ----------------

    @ParameterizedTest(name = "{0} 2개 -> {1}개 : {2}")
    @CsvSource({
            "Q01, 5, 200, 5",
            "Q02, 1, 200, 1",
            "Q03, 10, 200, 10",
            "Q04, 11, 400, 2",
            "Q05, 0, 400, 2",
            "Q06, -1, 400, 2"})
    void changeQuantity(String no, String quantity, int expected, int result) throws Exception {
        Long cartItemId = addItem(me, saveProduct("의자", 1000, 10), 2);
        change(me, cartItemId, quantity).andExpect(status().is(expected));
        assertThat(items(me)).singleElement().extracting(CartItem::getQuantity).isEqualTo(result);
    }

    @Test
    @DisplayName("Q01 수량을 바꾸면 바뀐 장바구니 전체를 보냄")
    void changeReturnsCart() throws Exception {
        Long cartItemId = addItem(me, saveProduct("의자", 39000, 10), 2);
        change(me, cartItemId, "3").andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].quantity").value(3))
                .andExpect(jsonPath("$.totalPrice").value(117000));
    }

    @ParameterizedTest(name = "{0} 수량 {1} -> 400, 2개 유지")
    @CsvSource(value = {"Q07 | \"abc\"", "Q08 | null"}, delimiter = '|')
    void changeWrongValue(String no, String quantity) throws Exception {
        Long cartItemId = addItem(me, saveProduct("의자", 1000, 10), 2);
        change(me, cartItemId, quantity).andExpect(status().isBadRequest());
        assertThat(items(me)).singleElement().extracting(CartItem::getQuantity).isEqualTo(2);
    }

    @Test
    @DisplayName("Q09 판매 중지된 상품은 수량을 바꿀 수 없음")
    void changeStopProduct() throws Exception {
        Long productId = saveProduct("의자", 1000, 10);
        Long cartItemId = addItem(me, productId, 2);
        updateProduct(productId, 1000, 10, ProductStatus.STOP);
        change(me, cartItemId, "3").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("판매가 중지된 상품입니다."));
    }

    @Test
    @DisplayName("Q10 삭제하면 그 상품만 없어짐")
    void removeItem() throws Exception {
        Long first = addItem(me, saveProduct("의자", 1000, 10), 1);
        addItem(me, saveProduct("텐트", 1000, 10), 1);
        remove(me, first).andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].name").value("ZZTEST 텐트"));
    }

    @Test
    @DisplayName("Q11 이미 삭제한 상품을 다시 삭제해도 200")
    void removeTwice() throws Exception {
        Long cartItemId = addItem(me, saveProduct("의자", 1000, 10), 1);
        remove(me, cartItemId).andExpect(status().isOk());
        remove(me, cartItemId).andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(0));
    }

    @Test
    @DisplayName("Q12 없는 번호의 수량 변경은 400과 안내 문구")
    void changeNoItem() throws Exception {
        change(me, 0, "1").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("장바구니에 없는 상품입니다."));
    }

    // ---------------- 조회와 합계 (GET /api/cart) ----------------

    @Test
    @DisplayName("T01 빈 장바구니")
    void emptyCart() throws Exception {
        view(me).andExpect(jsonPath("$.items.length()").value(0))
                .andExpect(jsonPath("$.totalPrice").value(0));
    }

    @Test
    @DisplayName("T02 금액과 합계 계산")
    void totalPrice() throws Exception {
        addItem(me, saveProduct("의자", 39000, 20), 2);
        addItem(me, saveProduct("컵", 5000, 20), 3);
        view(me).andExpect(jsonPath("$.items[0].totalPrice").value(78000))
                .andExpect(jsonPath("$.items[1].totalPrice").value(15000))
                .andExpect(jsonPath("$.orderableCount").value(2))
                .andExpect(jsonPath("$.totalPrice").value(93000));
    }

    @Test
    @DisplayName("T03 int 범위를 넘는 큰 금액")
    void bigPrice() throws Exception {
        addItem(me, saveProduct("비싼 상품", 99_000_000, 200), 99);
        view(me).andExpect(jsonPath("$.totalPrice").value(9_801_000_000L));
    }

    @ParameterizedTest(name = "{0} 3개 담은 다음 재고 {1}개, 상태 {2} -> {3}")
    @CsvSource(value = {
            "T04 | 0 | SALE | 품절된 상품입니다.",
            "T05 | 10 | STOP | 판매가 중지된 상품입니다.",
            "T06 | 2 | SALE | 재고가 2개 남았습니다. 수량을 줄여 주세요."}, delimiter = '|')
    void problemAfterAdd(String no, int stock, ProductStatus status, String problem) throws Exception {
        Long productId = saveProduct("의자", 1000, 10);
        addItem(me, productId, 3);
        updateProduct(productId, 1000, stock, status);
        view(me).andExpect(jsonPath("$.items[0].problem").value(problem))
                .andExpect(jsonPath("$.orderableCount").value(0))
                .andExpect(jsonPath("$.totalPrice").value(0));
    }

    @Test
    @DisplayName("T07 담은 수량과 재고가 같으면 합계에 포함 (경계값)")
    void sameStock() throws Exception {
        Long productId = saveProduct("의자", 1000, 10);
        addItem(me, productId, 3);
        updateProduct(productId, 1000, 3, ProductStatus.SALE);
        view(me).andExpect(jsonPath("$.items[0].problem").value(nullValue()))
                .andExpect(jsonPath("$.items[0].maxQuantity").value(3))
                .andExpect(jsonPath("$.totalPrice").value(3000));
    }

    @Test
    @DisplayName("T08 담은 다음 가격이 바뀌면 현재 가격으로 계산")
    void priceChanged() throws Exception {
        Long productId = saveProduct("의자", 39000, 10);
        addItem(me, productId, 2);
        updateProduct(productId, 10000, 10, ProductStatus.SALE);
        view(me).andExpect(jsonPath("$.items[0].price").value(10000))
                .andExpect(jsonPath("$.totalPrice").value(20000));
    }

    @Test
    @DisplayName("T09 상품 이름의 스크립트는 글자 그대로 보냄 (React가 글자로 출력)")
    void scriptName() throws Exception {
        addItem(me, saveProduct("<script>alert(1)</script>", 1000, 10), 1);
        view(me).andExpect(jsonPath("$.items[0].name").value("ZZTEST <script>alert(1)</script>"));
    }

    // ---------------- 로그인과 권한 ----------------

    @Test
    @DisplayName("P01 로그인하지 않고 장바구니를 보면 401")
    void viewWithoutLogin() throws Exception {
        mockMvc.perform(get("/api/cart")).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("P02 로그인하지 않고 담기, 변경, 삭제를 하면 401")
    void changeWithoutLogin() throws Exception {
        mockMvc.perform(post("/api/cart/items").with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("{\"productId\": 1, \"quantity\": 1}"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(patch("/api/cart/items/1").with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("{\"quantity\": 1}"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(delete("/api/cart/items/1").with(csrf())).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("P03 CSRF 토큰 없이 담으면 403")
    void withoutCsrf() throws Exception {
        mockMvc.perform(post("/api/cart/items").with(user(me))
                .contentType(MediaType.APPLICATION_JSON).content("{\"productId\": 1, \"quantity\": 1}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("P06 다른 회원의 장바구니는 보이지 않음")
    void otherCartHidden() throws Exception {
        addItem(other, saveProduct("의자", 1000, 10), 1);
        view(me).andExpect(jsonPath("$.items.length()").value(0));
    }

    @Test
    @DisplayName("P07 다른 회원의 수량을 바꿀 수 없음")
    void changeOtherItem() throws Exception {
        Long cartItemId = addItem(other, saveProduct("의자", 1000, 10), 1);
        change(me, cartItemId, "5").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("장바구니에 없는 상품입니다."));
        assertThat(items(other)).singleElement().extracting(CartItem::getQuantity).isEqualTo(1);
    }

    @Test
    @DisplayName("P08 다른 회원의 상품을 삭제할 수 없음")
    void removeOtherItem() throws Exception {
        Long cartItemId = addItem(other, saveProduct("의자", 1000, 10), 1);
        remove(me, cartItemId).andExpect(status().isOk());
        assertThat(items(other)).hasSize(1);
    }

    @Test
    @DisplayName("P09 회원 번호를 거짓으로 보내도 다른 회원의 장바구니에 담기지 않음")
    void fakeMemberId() throws Exception {
        Long productId = saveProduct("의자", 1000, 10);
        // CartAddRequest에는 memberId가 없으므로 이 값은 사용되지 않습니다.
        mockMvc.perform(post("/api/cart/items").with(user(me)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"productId\": " + productId + ", \"quantity\": 1, \"memberId\": " + other.getMemberId() + "}"));
        assertThat(items(other)).isEmpty();
    }

    @Test
    @DisplayName("P10 두 회원이 같은 상품을 담으면 각각 저장")
    void twoMembers() throws Exception {
        Long productId = saveProduct("의자", 1000, 10);
        add(me, productId, "1").andExpect(status().isCreated());
        add(other, productId, "2").andExpect(status().isCreated());
        assertThat(items(me)).singleElement().extracting(CartItem::getQuantity).isEqualTo(1);
        assertThat(items(other)).singleElement().extracting(CartItem::getQuantity).isEqualTo(2);
    }
}
