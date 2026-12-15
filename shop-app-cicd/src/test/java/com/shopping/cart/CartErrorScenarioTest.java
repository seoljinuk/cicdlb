package com.shopping.cart;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.hamcrest.Matchers;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import com.shopping.member.LoginMember;
import com.shopping.member.MemberRepository;
import com.shopping.product.Product;
import com.shopping.product.ProductStatus;

import jakarta.persistence.EntityManager;

// spring_react_03_cart 문서의 경계값과 오류 시나리오(BC : 담기, BQ : 수량 변경과 삭제, BT : 조회와 합계, BP : 권한)를 검사합니다.
// 데이터베이스에 가입되어 있는 회원 2명(박도윤, 김민준)과 sample_products.sql의 상품을 사용합니다.
// 상품의 재고, 가격, 판매 상태를 바꾸는 테스트도 끝나면 자동으로 취소(rollback)되므로 실제 데이터는 바뀌지 않습니다.
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class CartErrorScenarioTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private MemberRepository memberRepository;

    @Autowired
    private CartItemRepository cartItemRepository;

    @Autowired
    private EntityManager entityManager;

    private LoginMember doyun;
    private LoginMember minjun;

    private Long chair;     // 접이식 캠핑 의자 : 39,000원, 재고 20개
    private Long ramen;     // 매운맛 라면 5개 : 5,000원, 재고 200개 (최대 수량 99개 확인용)
    private Long firepit;   // 휴대용 화로대 : 재고 0개 (품절)
    private Long oldBook;   // 옛날 컴퓨터 이야기 : 판매 중지 (STOP)

    @BeforeEach
    void setUp() {
        doyun = loginMember("doyun@example.com");
        minjun = loginMember("minjun@example.com");

        chair = productId("접이식 캠핑 의자");
        ramen = productId("매운맛 라면 5개");
        firepit = productId("휴대용 화로대");
        oldBook = productId("옛날 컴퓨터 이야기");

        // 의자의 재고가 20개가 아니면 경계값이 달라지므로 먼저 확인합니다.
        assertThat(entityManager.find(Product.class, chair).getStock())
                .as("접이식 캠핑 의자의 재고가 20개가 아닙니다. sample_products.sql의 값을 확인해 주세요.")
                .isEqualTo(20);

        // 화면에서 미리 담아 둔 상품이 있으면 결과가 달라지므로 비우고 시작합니다. (테스트가 끝나면 되돌아갑니다.)
        clearCart(doyun);
        clearCart(minjun);
    }

    // ---------------- 준비와 요청 ----------------

    private LoginMember loginMember(String email) {
        return new LoginMember(memberRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalStateException(email + " 회원이 없습니다. 먼저 회원 가입을 해 주세요.")));
    }

    private Long productId(String name) {
        List<Product> found = entityManager
                .createQuery("select p from Product p where p.name = :name order by p.productId", Product.class)
                .setParameter("name", name)
                .getResultList();
        assertThat(found).as(name + " 상품이 없습니다. sample_products.sql을 실행해 주세요.").isNotEmpty();
        return found.getFirst().getProductId();
    }

    private void clearCart(LoginMember member) {
        cartItemRepository.deleteAll(cartItemRepository.findCart(member.getMemberId()));
        cartItemRepository.flush();
    }

    // POST /api/cart/items : 글자, 빈 값도 보낼 수 있도록 JSON을 문자열로 만듭니다.
    private ResultActions add(LoginMember member, Object productId, Object quantity) throws Exception {
        return mockMvc.perform(post("/api/cart/items").with(user(member)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"productId\": " + productId + ", \"quantity\": " + quantity + "}"));
    }

    // PATCH /api/cart/items/{cartItemId}
    private ResultActions change(LoginMember member, Object cartItemId, Object quantity) throws Exception {
        return mockMvc.perform(patch("/api/cart/items/" + cartItemId).with(user(member)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("{\"quantity\": " + quantity + "}"));
    }

    // DELETE /api/cart/items/{cartItemId}
    private ResultActions remove(LoginMember member, Object cartItemId) throws Exception {
        return mockMvc.perform(delete("/api/cart/items/" + cartItemId).with(user(member)).with(csrf()));
    }

    // GET /api/cart : 데이터베이스에서 다시 읽은 값으로 검사합니다.
    private ResultActions view(LoginMember member) throws Exception {
        entityManager.flush();
        entityManager.clear();
        return mockMvc.perform(get("/api/cart").with(user(member))).andExpect(status().isOk());
    }

    // 상품을 담고 장바구니 번호를 돌려줍니다.
    private Long addItem(LoginMember member, Long productId, int quantity) throws Exception {
        add(member, productId, quantity).andExpect(status().isCreated());
        return cartItemRepository.findByMemberMemberIdAndProductProductId(member.getMemberId(), productId)
                .orElseThrow().getCartItemId();
    }

    // 회원이 담은 상품의 수량입니다. 담겨 있지 않으면 0입니다.
    private int quantity(LoginMember member, Long productId) {
        entityManager.flush();
        entityManager.clear();
        return cartItemRepository.findByMemberMemberIdAndProductProductId(member.getMemberId(), productId)
                .map(CartItem::getQuantity).orElse(0);
    }

    // 상품의 가격, 재고, 판매 상태를 바꿉니다. (테스트가 끝나면 원래대로 되돌아갑니다.)
    private void updateProduct(Long productId, int price, int stock, ProductStatus status) {
        entityManager.flush();
        entityManager.createQuery("""
                update Product p set p.price = :price, p.stock = :stock, p.status = :status
                where p.productId = :id""")
                .setParameter("price", price).setParameter("stock", stock)
                .setParameter("status", status).setParameter("id", productId)
                .executeUpdate();
        entityManager.clear();
    }

    // ---------------- 담기 (박도윤) ----------------

    @Test
    @DisplayName("BC01 최소 수량 1개 (경계값)")
    void addMin() throws Exception {
        add(doyun, chair, 1).andExpect(status().isCreated());
        assertThat(quantity(doyun, chair)).isEqualTo(1);
    }

    @Test
    @DisplayName("BC02 재고와 같은 수량 20개 (경계값)")
    void addSameAsStock() throws Exception {
        add(doyun, chair, 20).andExpect(status().isCreated());
        assertThat(quantity(doyun, chair)).isEqualTo(20);
    }

    @Test
    @DisplayName("BC03 재고보다 1개 많은 21개 (경계값)")
    void addOverStock() throws Exception {
        add(doyun, chair, 21).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("재고가 부족합니다. 현재 재고는 20개입니다."));
        assertThat(quantity(doyun, chair)).isZero();
    }

    @Test
    @DisplayName("BC04 수량 0개 (경계값)")
    void addZero() throws Exception {
        add(doyun, chair, 0).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("수량은 1개 이상이어야 합니다."));
    }

    @Test
    @DisplayName("BC05 음수 수량 -1개")
    void addNegative() throws Exception {
        add(doyun, chair, -1).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("수량은 1개 이상이어야 합니다."));
    }

    @Test
    @DisplayName("BC06 최대 수량 99개 (경계값)")
    void addMax() throws Exception {
        add(doyun, ramen, 99).andExpect(status().isCreated());
        assertThat(quantity(doyun, ramen)).isEqualTo(99);
    }

    @Test
    @DisplayName("BC07 최대 수량보다 1개 많은 100개 (경계값)")
    void addOverMax() throws Exception {
        add(doyun, ramen, 100).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("한 상품은 99개까지 담을 수 있습니다."));
        assertThat(quantity(doyun, ramen)).isZero();
    }

    @Test
    @DisplayName("BC08 int의 최댓값 2147483647개")
    void addIntMax() throws Exception {
        add(doyun, ramen, Integer.MAX_VALUE).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("한 상품은 99개까지 담을 수 있습니다."));
    }

    @Test
    @DisplayName("BC09 이미 담은 15개와 합하여 재고 초과 (15 + 6 = 21)")
    void addOverStockWithAlready() throws Exception {
        addItem(doyun, chair, 15);
        add(doyun, chair, 6).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("재고가 부족합니다. 현재 재고는 20개입니다. (이미 15개를 담았습니다.)"));
        assertThat(quantity(doyun, chair)).isEqualTo(15);
    }

    @Test
    @DisplayName("BC10 이미 담은 98개와 합하여 최대 수량 초과 (98 + 2 = 100)")
    void addOverMaxWithAlready() throws Exception {
        addItem(doyun, ramen, 98);
        add(doyun, ramen, 2).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("한 상품은 99개까지 담을 수 있습니다. (이미 98개를 담았습니다.)"));
        assertThat(quantity(doyun, ramen)).isEqualTo(98);
    }

    @Test
    @DisplayName("BC11 품절 상품 (휴대용 화로대)")
    void addSoldOut() throws Exception {
        add(doyun, firepit, 1).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("품절된 상품입니다."));
    }

    @Test
    @DisplayName("BC12 판매 중지 상품 (옛날 컴퓨터 이야기)")
    void addStop() throws Exception {
        add(doyun, oldBook, 1).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("상품을 찾을 수 없습니다."));
    }

    @Test
    @DisplayName("BC13 없는 상품 번호 0")
    void addNoProduct() throws Exception {
        add(doyun, 0, 1).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("BC14 상품 번호에 글자")
    void addProductIdText() throws Exception {
        add(doyun, "\"abc\"", 1).andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("BC15 수량에 글자")
    void addQuantityText() throws Exception {
        add(doyun, chair, "\"abc\"").andExpect(status().isBadRequest());
        assertThat(quantity(doyun, chair)).isZero();
    }

    @Test
    @DisplayName("BC16 수량 빈 값")
    void addQuantityNull() throws Exception {
        add(doyun, chair, null).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("수량을 입력해 주세요."));
    }

    @Test
    @DisplayName("BC17 상품 번호 빈 값")
    void addProductIdNull() throws Exception {
        add(doyun, null, 1).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("상품 번호가 없습니다."));
    }

    // ---------------- 수량 변경과 삭제 (박도윤, 의자 2개를 담은 상태) ----------------

    @Test
    @DisplayName("BQ01 재고와 같은 20개로 변경 (경계값)")
    void changeSameAsStock() throws Exception {
        Long cartItemId = addItem(doyun, chair, 2);
        change(doyun, cartItemId, 20).andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].quantity").value(20));
    }

    @Test
    @DisplayName("BQ02 재고보다 많은 21개로 변경 (경계값)")
    void changeOverStock() throws Exception {
        Long cartItemId = addItem(doyun, chair, 2);
        change(doyun, cartItemId, 21).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("재고가 부족합니다. 현재 재고는 20개입니다."));
        assertThat(quantity(doyun, chair)).isEqualTo(2);
    }

    @Test
    @DisplayName("BQ03 0개로 변경 (경계값)")
    void changeZero() throws Exception {
        Long cartItemId = addItem(doyun, chair, 2);
        change(doyun, cartItemId, 0).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("수량은 1개 이상이어야 합니다."));
        assertThat(quantity(doyun, chair)).isEqualTo(2);
    }

    @Test
    @DisplayName("BQ04 음수 -5개로 변경")
    void changeNegative() throws Exception {
        Long cartItemId = addItem(doyun, chair, 2);
        change(doyun, cartItemId, -5).andExpect(status().isBadRequest());
        assertThat(quantity(doyun, chair)).isEqualTo(2);
    }

    @Test
    @DisplayName("BQ05 최대 수량 99개로 변경 (경계값)")
    void changeMax() throws Exception {
        Long cartItemId = addItem(doyun, ramen, 2);
        change(doyun, cartItemId, 99).andExpect(status().isOk());
        assertThat(quantity(doyun, ramen)).isEqualTo(99);
    }

    @Test
    @DisplayName("BQ06 최대 수량보다 많은 100개로 변경 (경계값)")
    void changeOverMax() throws Exception {
        Long cartItemId = addItem(doyun, ramen, 2);
        change(doyun, cartItemId, 100).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("한 상품은 99개까지 담을 수 있습니다."));
        assertThat(quantity(doyun, ramen)).isEqualTo(2);
    }

    @Test
    @DisplayName("BQ07 수량에 글자")
    void changeText() throws Exception {
        Long cartItemId = addItem(doyun, chair, 2);
        change(doyun, cartItemId, "\"abc\"").andExpect(status().isBadRequest());
        assertThat(quantity(doyun, chair)).isEqualTo(2);
    }

    @Test
    @DisplayName("BQ08 수량 빈 값")
    void changeNull() throws Exception {
        Long cartItemId = addItem(doyun, chair, 2);
        change(doyun, cartItemId, null).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("수량을 입력해 주세요."));
        assertThat(quantity(doyun, chair)).isEqualTo(2);
    }

    @Test
    @DisplayName("BQ09 담은 다음 판매 중지된 상품의 수량 변경")
    void changeAfterStop() throws Exception {
        Long cartItemId = addItem(doyun, chair, 2);
        updateProduct(chair, 39000, 20, ProductStatus.STOP);
        change(doyun, cartItemId, 3).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("판매가 중지된 상품입니다."));
    }

    @Test
    @DisplayName("BQ10 담은 다음 품절된 상품의 수량 변경")
    void changeAfterSoldOut() throws Exception {
        Long cartItemId = addItem(doyun, chair, 2);
        updateProduct(chair, 39000, 0, ProductStatus.SALE);
        change(doyun, cartItemId, 1).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("품절된 상품입니다."));
    }

    @Test
    @DisplayName("BQ11 없는 장바구니 번호 0의 수량 변경")
    void changeNoItem() throws Exception {
        change(doyun, 0, 1).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("장바구니에 없는 상품입니다."));
    }

    @Test
    @DisplayName("BQ12 장바구니 번호에 글자")
    void changeIdText() throws Exception {
        change(doyun, "abc", 1).andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("BQ13 같은 상품을 두 번 삭제")
    void removeTwice() throws Exception {
        Long cartItemId = addItem(doyun, chair, 2);
        remove(doyun, cartItemId).andExpect(status().isOk());
        remove(doyun, cartItemId).andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(0));
    }

    // ---------------- 조회와 합계 (박도윤, 의자 3개 + 라면 2개 = 127,000원) ----------------

    private void addTwoItems() throws Exception {
        addItem(doyun, chair, 3);    // 39,000원 × 3개 = 117,000원
        addItem(doyun, ramen, 2);    //  5,000원 × 2개 =  10,000원
    }

    @Test
    @DisplayName("BT01 처음 상태의 합계 127,000원")
    void totalFirst() throws Exception {
        addTwoItems();
        view(doyun).andExpect(jsonPath("$.orderableCount").value(2))
                .andExpect(jsonPath("$.totalPrice").value(127000));
    }

    @Test
    @DisplayName("BT02 담은 다음 의자 품절 : 합계에서 제외, 수량 칸 최댓값 0")
    void totalAfterSoldOut() throws Exception {
        addTwoItems();
        updateProduct(chair, 39000, 0, ProductStatus.SALE);
        view(doyun).andExpect(jsonPath("$.items[0].problem").value("품절된 상품입니다."))
                .andExpect(jsonPath("$.items[0].maxQuantity").value(0))
                .andExpect(jsonPath("$.orderableCount").value(1))
                .andExpect(jsonPath("$.totalPrice").value(10000));
    }

    @Test
    @DisplayName("BT03 담은 다음 의자 판매 중지 : 합계에서 제외, 링크 없음(onSale false)")
    void totalAfterStop() throws Exception {
        addTwoItems();
        updateProduct(chair, 39000, 20, ProductStatus.STOP);
        view(doyun).andExpect(jsonPath("$.items[0].problem").value("판매가 중지된 상품입니다."))
                .andExpect(jsonPath("$.items[0].onSale").value(false))
                .andExpect(jsonPath("$.totalPrice").value(10000));
    }

    @Test
    @DisplayName("BT04 담은 다음 의자 재고 2개 : 담은 3개보다 적어서 합계에서 제외")
    void totalAfterLowStock() throws Exception {
        addTwoItems();
        updateProduct(chair, 39000, 2, ProductStatus.SALE);
        view(doyun).andExpect(jsonPath("$.items[0].problem").value("재고가 2개 남았습니다. 수량을 줄여 주세요."))
                .andExpect(jsonPath("$.totalPrice").value(10000));
    }

    @Test
    @DisplayName("BT05 담은 다음 의자 재고 3개 : 담은 수량과 같아서 합계에 포함 (경계값)")
    void totalAfterSameStock() throws Exception {
        addTwoItems();
        updateProduct(chair, 39000, 3, ProductStatus.SALE);
        view(doyun).andExpect(jsonPath("$.items[0].problem").value(Matchers.nullValue()))
                .andExpect(jsonPath("$.items[0].maxQuantity").value(3))
                .andExpect(jsonPath("$.totalPrice").value(127000));
    }

    @Test
    @DisplayName("BT06 담은 다음 의자 가격 10,000원 : 현재 가격으로 계산")
    void totalAfterPriceChange() throws Exception {
        addTwoItems();
        updateProduct(chair, 10000, 20, ProductStatus.SALE);
        view(doyun).andExpect(jsonPath("$.items[0].totalPrice").value(30000))
                .andExpect(jsonPath("$.totalPrice").value(40000));
    }

    @Test
    @DisplayName("BT07 재고가 99개보다 많은 라면은 수량 칸 최댓값 99")
    void maxQuantity() throws Exception {
        addTwoItems();
        view(doyun).andExpect(jsonPath("$.items[0].maxQuantity").value(20))
                .andExpect(jsonPath("$.items[1].maxQuantity").value(99));
    }

    // ---------------- 로그인과 권한 ----------------

    @Test
    @DisplayName("BP01 로그인하지 않고 장바구니 보기 : 401")
    void viewWithoutLogin() throws Exception {
        mockMvc.perform(get("/api/cart")).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("BP02 로그인하지 않고 담기, 변경, 삭제 : 401")
    void changeWithoutLogin() throws Exception {
        mockMvc.perform(post("/api/cart/items").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"productId\": " + chair + ", \"quantity\": 1}"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(patch("/api/cart/items/1").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"quantity\": 1}"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(delete("/api/cart/items/1").with(csrf())).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("BP03 CSRF 토큰 없이 담기 : 403")
    void addWithoutCsrf() throws Exception {
        mockMvc.perform(post("/api/cart/items").with(user(doyun)).contentType(MediaType.APPLICATION_JSON)
                .content("{\"productId\": " + chair + ", \"quantity\": 1}"))
                .andExpect(status().isForbidden());
        assertThat(quantity(doyun, chair)).isZero();
    }

    @Test
    @DisplayName("BP04 김민준이 박도윤의 의자 수량을 변경 : 400, 박도윤은 그대로")
    void changeOtherCart() throws Exception {
        Long doyunChair = addItem(doyun, chair, 3);
        change(minjun, doyunChair, 1).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("장바구니에 없는 상품입니다."));
        assertThat(quantity(doyun, chair)).isEqualTo(3);
    }

    @Test
    @DisplayName("BP05 김민준이 박도윤의 의자를 삭제 : 무시, 박도윤은 그대로")
    void removeOtherCart() throws Exception {
        Long doyunChair = addItem(doyun, chair, 3);
        remove(minjun, doyunChair).andExpect(status().isOk());
        assertThat(quantity(doyun, chair)).isEqualTo(3);
    }

    @Test
    @DisplayName("BP06 김민준이 박도윤의 회원 번호를 함께 보내도 박도윤의 장바구니에 담기지 않음")
    void fakeMemberId() throws Exception {
        mockMvc.perform(post("/api/cart/items").with(user(minjun)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"productId\": " + chair + ", \"quantity\": 1, \"memberId\": " + doyun.getMemberId() + "}"));
        assertThat(quantity(doyun, chair)).isZero();
    }
}
