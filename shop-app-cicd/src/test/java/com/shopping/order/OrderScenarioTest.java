package com.shopping.order;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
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
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

import com.shopping.cart.CartItemRepository;
import com.shopping.cart.CartService;
import com.shopping.member.LoginMember;
import com.shopping.member.MemberRepository;
import com.shopping.product.Product;
import com.shopping.product.ProductRepository;
import com.shopping.product.ProductStatus;

import jakarta.persistence.EntityManager;

// spring_react_04_orders 문서의 주문 시나리오(OS)를 검사합니다.
// 데이터베이스에 가입되어 있는 회원 2명(박도윤, 김민준)과 sample_products.sql의 상품을 사용합니다.
// 테스트가 끝나면 자동으로 취소(rollback)되므로 실제 주문, 장바구니, 재고는 바뀌지 않습니다.
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class OrderScenarioTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private MemberRepository memberRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private CartItemRepository cartItemRepository;

    @Autowired
    private CartService cartService;

    @Autowired
    private EntityManager entityManager;

    // 관리자로 로그인한 요청입니다.
    private final RequestPostProcessor admin = user("admin-test@example.com").roles("ADMIN");

    private LoginMember doyun;
    private LoginMember minjun;

    private Long chair;     // 접이식 캠핑 의자 : 39,000원, 재고 20개
    private Long lantern;   // LED 캠핑 랜턴 : 27,000원, 재고 70개
    private Long coffee;    // 아메리카노 캡슐 커피 30개 : 18,000원, 재고 90개
    private Long shoes;     // 러닝화 : 79,000원, 재고 33개

    // 시나리오의 처음 상태를 만듭니다.
    // 박도윤 : 의자 2개, 랜턴 3개, 커피 1개 (177,000원) / 김민준 : 의자 1개, 러닝화 2개 (197,000원)
    @BeforeEach
    void setUp() {
        doyun = loginMember("doyun@example.com");
        minjun = loginMember("minjun@example.com");

        chair = productId("접이식 캠핑 의자");
        lantern = productId("LED 캠핑 랜턴");
        coffee = productId("아메리카노 캡슐 커피 30개");
        shoes = productId("러닝화");

        // 화면에서 확인하면서 바뀐 가격과 재고를 샘플 값으로 맞춥니다. (테스트가 끝나면 되돌아갑니다.)
        resetProduct(chair, 39000, 20);
        resetProduct(lantern, 27000, 70);
        resetProduct(coffee, 18000, 90);
        resetProduct(shoes, 79000, 33);

        // 화면에서 미리 담아 둔 상품이 있으면 결과가 달라지므로 비우고 시작합니다.
        clearCart(doyun);
        clearCart(minjun);

        addCart(doyun, chair, 2);
        addCart(doyun, lantern, 3);
        addCart(doyun, coffee, 1);
        addCart(minjun, chair, 1);
        addCart(minjun, shoes, 2);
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

    private void resetProduct(Long productId, int price, int stock) {
        entityManager.createQuery("""
                update Product p set p.price = :price, p.stock = :stock, p.status = :status
                where p.productId = :id""")
                .setParameter("price", price).setParameter("stock", stock)
                .setParameter("status", ProductStatus.SALE).setParameter("id", productId)
                .executeUpdate();
        entityManager.clear();
    }

    private void clearCart(LoginMember member) {
        cartItemRepository.deleteAll(cartItemRepository.findCart(member.getMemberId()));
        cartItemRepository.flush();
    }

    private void addCart(LoginMember member, Long productId, int quantity) {
        cartService.add(member.getMemberId(), productId, quantity);
        sync();
    }

    // 변경한 내용을 데이터베이스에 보내고, 다음 조회는 데이터베이스에서 다시 읽도록 합니다.
    private void sync() {
        entityManager.flush();
        entityManager.clear();
    }

    private int stock(Long productId) {
        sync();
        return productRepository.findById(productId).orElseThrow().getStock();
    }

    private int cartSize(LoginMember member) {
        sync();
        return cartItemRepository.findCart(member.getMemberId()).size();
    }

    // POST /api/orders : 배송 정보와 확인한 금액을 보냅니다.
    private ResultActions place(LoginMember member, String receiverName, long expectedTotal) throws Exception {
        String json = """
                {"receiverName": "%s", "receiverPhone": "010-1234-5678", "zipcode": "12345",
                 "address": "서울시 강남구 테헤란로 1", "addressDetail": "101호",
                 "saveAddress": false, "expectedTotal": %d}""".formatted(receiverName, expectedTotal);
        return mockMvc.perform(post("/api/orders").with(user(member)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(json));
    }

    // 주문하고 주문 번호를 돌려줍니다.
    private Long placeOrder(LoginMember member, String receiverName, long expectedTotal) throws Exception {
        MvcResult result = place(member, receiverName, expectedTotal).andExpect(status().isCreated()).andReturn();
        String body = result.getResponse().getContentAsString();
        sync();
        return Long.valueOf(body.replaceAll("(?s).*\"orderId\"\\s*:\\s*(\\d+).*", "$1"));
    }

    private ResultActions cancel(LoginMember member, Long orderId) throws Exception {
        return mockMvc.perform(post("/api/orders/" + orderId + "/cancel").with(user(member)).with(csrf()));
    }

    // ---------------- 시나리오 ----------------

    @Test
    @DisplayName("OS01 박도윤의 주문서 : 3종류, 합계 177,000원, 받는 사람은 회원 이름")
    void doyunForm() throws Exception {
        mockMvc.perform(get("/api/orders/new").with(user(doyun)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(3))
                .andExpect(jsonPath("$.totalPrice").value(177000))
                .andExpect(jsonPath("$.receiverName").value(doyun.getName()));
    }

    @Test
    @DisplayName("OS02 박도윤이 주문하면 177,000원, 장바구니가 비고 재고가 줄어듦")
    void doyunOrder() throws Exception {
        Long orderId = placeOrder(doyun, "박도윤", 177000);

        mockMvc.perform(get("/api/orders/" + orderId).with(user(doyun)))
                .andExpect(jsonPath("$.totalPrice").value(177000))
                .andExpect(jsonPath("$.items.length()").value(3))
                .andExpect(jsonPath("$.statusLabel").value("결제 완료"))
                .andExpect(jsonPath("$.delivery.statusLabel").value("배송 준비"));
        assertThat(cartSize(doyun)).isZero();
        assertThat(stock(chair)).isEqualTo(18);
        assertThat(stock(lantern)).isEqualTo(67);
        assertThat(stock(coffee)).isEqualTo(89);
    }

    @Test
    @DisplayName("OS03 김민준이 주문하면 197,000원, 상품 2종류")
    void minjunOrder() throws Exception {
        Long orderId = placeOrder(minjun, "김민준", 197000);

        mockMvc.perform(get("/api/orders/" + orderId).with(user(minjun)))
                .andExpect(jsonPath("$.totalPrice").value(197000))
                .andExpect(jsonPath("$.items.length()").value(2));
        assertThat(stock(shoes)).isEqualTo(31);
    }

    @Test
    @DisplayName("OS04 두 회원이 모두 주문하면 의자 재고 3개 감소, 주문 내역은 각자의 것만 보임")
    void bothOrder() throws Exception {
        Long doyunOrder = placeOrder(doyun, "박도윤", 177000);
        Long minjunOrder = placeOrder(minjun, "김민준", 197000);

        assertThat(stock(chair)).isEqualTo(17);
        mockMvc.perform(get("/api/orders").with(user(doyun)))
                .andExpect(jsonPath("$.content[0].orderId").value(doyunOrder))
                .andExpect(jsonPath("$.content[0].title").value("접이식 캠핑 의자 외 2종류"));
        mockMvc.perform(get("/api/orders").with(user(minjun)))
                .andExpect(jsonPath("$.content[0].orderId").value(minjunOrder));
        // 상대 회원의 주문 상세는 볼 수 없습니다.
        mockMvc.perform(get("/api/orders/" + minjunOrder).with(user(doyun))).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("OS05 박도윤이 주문을 취소하면 재고가 처음 값으로 돌아옴")
    void doyunCancel() throws Exception {
        Long orderId = placeOrder(doyun, "박도윤", 177000);
        cancel(doyun, orderId).andExpect(status().isOk())
                .andExpect(jsonPath("$.statusLabel").value("취소됨"))
                .andExpect(jsonPath("$.delivery.statusLabel").value("배송 취소"));
        assertThat(stock(chair)).isEqualTo(20);
        assertThat(stock(lantern)).isEqualTo(70);
        assertThat(stock(coffee)).isEqualTo(90);
    }

    @Test
    @DisplayName("OS06 관리자가 김민준의 주문을 준비 -> 발송 -> 배송 완료, 배송 중부터는 취소 불가")
    void adminShipsMinjun() throws Exception {
        Long orderId = placeOrder(minjun, "김민준", 197000);

        mockMvc.perform(post("/api/admin/orders/" + orderId + "/prepare").with(admin).with(csrf()))
                .andExpect(jsonPath("$.statusLabel").value("상품 준비 중"));
        mockMvc.perform(post("/api/admin/orders/" + orderId + "/ship").with(admin).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"courier\": \"연습택배\", \"trackingNo\": \"98765432101\"}"))
                .andExpect(jsonPath("$.statusLabel").value("배송 중"));
        cancel(minjun, orderId).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("취소할 수 없는 주문입니다. (현재 상태 : 배송 중)"));
        mockMvc.perform(post("/api/admin/orders/" + orderId + "/deliver").with(admin).with(csrf()))
                .andExpect(jsonPath("$.statusLabel").value("배송 완료"));

        // 김민준의 주문 상세에서 운송장 번호를 볼 수 있습니다.
        mockMvc.perform(get("/api/orders/" + orderId).with(user(minjun)))
                .andExpect(jsonPath("$.delivery.trackingNo").value("98765432101"))
                .andExpect(jsonPath("$.cancelable").value(false));
    }

    @Test
    @DisplayName("OS07 김민준은 박도윤의 주문을 취소할 수 없음")
    void cannotCancelOtherOrder() throws Exception {
        Long orderId = placeOrder(doyun, "박도윤", 177000);
        cancel(minjun, orderId).andExpect(status().isNotFound());
        mockMvc.perform(get("/api/orders/" + orderId).with(user(doyun)))
                .andExpect(jsonPath("$.statusLabel").value("결제 완료"));
        assertThat(stock(chair)).isEqualTo(18);
    }
}
