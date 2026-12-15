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

import jakarta.persistence.EntityManager;

// spring_react_03_cart 문서의 테스트 시나리오(SC)를 검사합니다.
// 데이터베이스에 가입되어 있는 회원 2명(박도윤, 김민준)과 sample_products.sql의 상품을 사용합니다.
// 테스트가 끝나면 자동으로 취소(rollback)되므로 실제 장바구니는 바뀌지 않습니다.
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class CartScenarioTest {

    private static final String DOYUN = "doyun@example.com";
    private static final String MINJUN = "minjun@example.com";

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

    private Long chair;     // 접이식 캠핑 의자 39,000원
    private Long lantern;   // LED 캠핑 랜턴 27,000원
    private Long coffee;    // 아메리카노 캡슐 커피 30개 18,000원
    private Long shoes;     // 러닝화 79,000원

    // 시나리오의 처음 상태를 만듭니다.
    // 박도윤 : 의자 2개, 랜턴 3개, 커피 1개 (3종류) / 김민준 : 의자 1개, 러닝화 2개 (2종류)
    @BeforeEach
    void setUp() throws Exception {
        doyun = loginMember(DOYUN);
        minjun = loginMember(MINJUN);

        chair = productId("접이식 캠핑 의자");
        lantern = productId("LED 캠핑 랜턴");
        coffee = productId("아메리카노 캡슐 커피 30개");
        shoes = productId("러닝화");

        // 화면에서 미리 담아 둔 상품이 있으면 결과가 달라지므로 비우고 시작합니다. (테스트가 끝나면 되돌아갑니다.)
        clearCart(doyun);
        clearCart(minjun);

        add(doyun, chair, 2);
        add(doyun, lantern, 3);
        add(doyun, coffee, 1);

        add(minjun, chair, 1);
        add(minjun, shoes, 2);
    }

    // 이메일로 가입된 회원을 찾아 로그인 정보로 만듭니다.
    private LoginMember loginMember(String email) {
        return new LoginMember(memberRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalStateException(email + " 회원이 없습니다. 먼저 회원 가입을 해 주세요.")));
    }

    // 상품 이름으로 상품 번호를 찾습니다.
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

    // POST /api/cart/items
    private void add(LoginMember member, Long productId, int quantity) throws Exception {
        mockMvc.perform(post("/api/cart/items").with(user(member)).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productId\": " + productId + ", \"quantity\": " + quantity + "}"))
                .andExpect(status().isCreated());
    }

    // GET /api/cart
    private ResultActions view(LoginMember member) throws Exception {
        entityManager.flush();
        entityManager.clear();
        return mockMvc.perform(get("/api/cart").with(user(member))).andExpect(status().isOk());
    }

    // 회원의 장바구니에서 상품의 장바구니 번호를 찾습니다.
    private Long cartItemId(LoginMember member, Long productId) {
        return cartItemRepository.findByMemberMemberIdAndProductProductId(member.getMemberId(), productId)
                .orElseThrow().getCartItemId();
    }

    @Test
    @DisplayName("SC01 박도윤이 상품 3종류를 담으면 3행, 합계 177,000원")
    void doyunCart() throws Exception {
        view(doyun)
                .andExpect(jsonPath("$.items.length()").value(3))
                .andExpect(jsonPath("$.items[0].totalPrice").value(78000))    // 39,000원 × 2개
                .andExpect(jsonPath("$.items[1].totalPrice").value(81000))    // 27,000원 × 3개
                .andExpect(jsonPath("$.items[2].totalPrice").value(18000))    // 18,000원 × 1개
                .andExpect(jsonPath("$.orderableCount").value(3))
                .andExpect(jsonPath("$.totalPrice").value(177000));
    }

    @Test
    @DisplayName("SC02 김민준이 상품 2종류를 담으면 2행, 합계 197,000원")
    void minjunCart() throws Exception {
        view(minjun)
                .andExpect(jsonPath("$.items.length()").value(2))
                .andExpect(jsonPath("$.items[0].totalPrice").value(39000))    // 39,000원 × 1개
                .andExpect(jsonPath("$.items[1].totalPrice").value(158000))   // 79,000원 × 2개
                .andExpect(jsonPath("$.orderableCount").value(2))
                .andExpect(jsonPath("$.totalPrice").value(197000));
    }

    @Test
    @DisplayName("SC03 같은 상품(의자)을 담아도 두 회원의 장바구니는 따로 저장")
    void separateCarts() {
        assertThat(cartItemId(doyun, chair)).isNotEqualTo(cartItemId(minjun, chair));
        assertThat(cartItemRepository.findCart(doyun.getMemberId()))
                .extracting(item -> item.getProduct().getName())
                .doesNotContain("러닝화");
        assertThat(cartItemRepository.findCart(minjun.getMemberId()))
                .extracting(item -> item.getProduct().getName())
                .doesNotContain("LED 캠핑 랜턴", "아메리카노 캡슐 커피 30개");
    }

    @Test
    @DisplayName("SC04 박도윤이 의자를 1개 더 담으면 수량 3개, 합계 216,000원")
    void doyunAddAgain() throws Exception {
        add(doyun, chair, 1);
        view(doyun)
                .andExpect(jsonPath("$.items.length()").value(3))
                .andExpect(jsonPath("$.items[0].quantity").value(3))
                .andExpect(jsonPath("$.totalPrice").value(216000));
        // 김민준의 의자는 그대로 1개입니다.
        view(minjun).andExpect(jsonPath("$.items[0].quantity").value(1));
    }

    @Test
    @DisplayName("SC05 김민준이 러닝화 수량을 1개로 바꾸면 합계 118,000원")
    void minjunChangeQuantity() throws Exception {
        mockMvc.perform(patch("/api/cart/items/" + cartItemId(minjun, shoes)).with(user(minjun)).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"quantity\": 1}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalPrice").value(118000));
    }

    @Test
    @DisplayName("SC06 박도윤이 커피를 삭제하면 2행, 합계 159,000원")
    void doyunRemove() throws Exception {
        mockMvc.perform(delete("/api/cart/items/" + cartItemId(doyun, coffee)).with(user(doyun)).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(2))
                .andExpect(jsonPath("$.totalPrice").value(159000));
    }

    @Test
    @DisplayName("SC07 김민준은 박도윤의 장바구니 상품을 바꾸거나 삭제할 수 없음")
    void cannotTouchOtherCart() throws Exception {
        Long doyunLantern = cartItemId(doyun, lantern);

        mockMvc.perform(patch("/api/cart/items/" + doyunLantern).with(user(minjun)).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"quantity\": 1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("장바구니에 없는 상품입니다."));
        mockMvc.perform(delete("/api/cart/items/" + doyunLantern).with(user(minjun)).with(csrf()))
                .andExpect(status().isOk());

        // 박도윤의 장바구니는 그대로입니다.
        view(doyun)
                .andExpect(jsonPath("$.items.length()").value(3))
                .andExpect(jsonPath("$.items[1].quantity").value(3))
                .andExpect(jsonPath("$.totalPrice").value(177000));
    }
}
