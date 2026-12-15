package com.shopping.order;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.LinkedHashMap;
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
import com.shopping.member.Role;
import com.shopping.product.Product;
import com.shopping.product.ProductRepository;
import com.shopping.product.ProductStatus;

import jakarta.persistence.EntityManager;

// spring_react_04_orders 문서의 경계값과 오류 시나리오(BO : 주문하기, BX : 주문 취소, BG : 관리자 배송 처리)를 검사합니다.
// 데이터베이스에 가입되어 있는 회원 2명(박도윤, 김민준)과 sample_products.sql의 상품을 사용합니다.
// 상품의 가격, 재고, 판매 상태를 바꾸는 테스트도 끝나면 자동으로 취소(rollback)되므로 실제 데이터는 바뀌지 않습니다.
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class OrderErrorScenarioTest {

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

    private final RequestPostProcessor admin = user("admin-test@example.com").roles("ADMIN");

    private LoginMember doyun;
    private LoginMember minjun;

    private Long chair;     // 접이식 캠핑 의자 : 39,000원, 재고 20개
    private Long lantern;   // LED 캠핑 랜턴 : 27,000원, 재고 70개
    private Long ramen;     // 매운맛 라면 5개 : 5,000원, 재고 200개 (최대 수량 99개 확인용)

    @BeforeEach
    void setUp() {
        doyun = loginMember("doyun@example.com");
        minjun = loginMember("minjun@example.com");

        chair = productId("접이식 캠핑 의자");
        lantern = productId("LED 캠핑 랜턴");
        ramen = productId("매운맛 라면 5개");

        // 경계값이 바뀌지 않도록 샘플 값으로 맞추고 시작합니다. (테스트가 끝나면 되돌아갑니다.)
        updateProduct(chair, 39000, 20, ProductStatus.SALE);
        updateProduct(lantern, 27000, 70, ProductStatus.SALE);
        updateProduct(ramen, 5000, 200, ProductStatus.SALE);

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

    private void sync() {
        entityManager.flush();
        entityManager.clear();
    }

    // 상품의 가격, 재고, 판매 상태를 바꿉니다.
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

    private void clearCart(LoginMember member) {
        cartItemRepository.deleteAll(cartItemRepository.findCart(member.getMemberId()));
        cartItemRepository.flush();
    }

    private void addCart(LoginMember member, Long productId, int quantity) {
        cartService.add(member.getMemberId(), productId, quantity);
        sync();
    }

    private int stock(Long productId) {
        sync();
        return productRepository.findById(productId).orElseThrow().getStock();
    }

    private int cartSize(LoginMember member) {
        sync();
        return cartItemRepository.findCart(member.getMemberId()).size();
    }

    // 주문 요청의 기본 값입니다. 테스트마다 필요한 값만 바꾸어 사용합니다.
    private Map<String, Object> form(Object expectedTotal) {
        Map<String, Object> form = new LinkedHashMap<>();
        form.put("receiverName", "박도윤");
        form.put("receiverPhone", "010-1234-5678");
        form.put("zipcode", "12345");
        form.put("address", "서울시 강남구 테헤란로 1");
        form.put("addressDetail", "101호");
        form.put("saveAddress", false);
        form.put("expectedTotal", expectedTotal);
        return form;
    }

    // 값을 JSON 문자열로 만듭니다. 글자는 따옴표로 감싸고, null과 숫자는 그대로 씁니다.
    private static String json(Map<String, Object> values) {
        StringBuilder json = new StringBuilder("{");
        for (Map.Entry<String, Object> entry : values.entrySet()) {
            if (json.length() > 1) json.append(", ");
            json.append('"').append(entry.getKey()).append("\": ");
            Object value = entry.getValue();
            json.append(value instanceof String text ? "\"" + text + "\"" : String.valueOf(value));
        }
        return json.append('}').toString();
    }

    private ResultActions place(LoginMember member, Map<String, Object> form) throws Exception {
        return mockMvc.perform(post("/api/orders").with(user(member)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(json(form)));
    }

    // 장바구니에 담고 주문한 다음 주문 번호를 돌려줍니다.
    private Long order(LoginMember member, Long productId, int quantity, long total) throws Exception {
        addCart(member, productId, quantity);
        MvcResult result = place(member, form(total)).andExpect(status().isCreated()).andReturn();
        sync();
        return Long.valueOf(result.getResponse().getContentAsString()
                .replaceAll("(?s).*\"orderId\"\\s*:\\s*(\\d+).*", "$1"));
    }

    private ResultActions cancel(LoginMember member, Long orderId) throws Exception {
        return mockMvc.perform(post("/api/orders/" + orderId + "/cancel").with(user(member)).with(csrf()));
    }

    private ResultActions adminAction(Long orderId, String action) throws Exception {
        return mockMvc.perform(post("/api/admin/orders/" + orderId + "/" + action).with(admin).with(csrf()));
    }

    private ResultActions ship(Long orderId, String trackingNo) throws Exception {
        return mockMvc.perform(post("/api/admin/orders/" + orderId + "/ship").with(admin).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"courier\": \"연습택배\", \"trackingNo\": \"" + trackingNo + "\"}"));
    }

    // ---------------- 주문하기 (박도윤) ----------------

    @Test
    @DisplayName("BO01 의자 재고 20개를 모두 주문 (경계값) : 재고 0개, 품절")
    void orderAllStock() throws Exception {
        order(doyun, chair, 20, 780000);
        assertThat(stock(chair)).isZero();
        mockMvc.perform(get("/api/products/" + chair)).andExpect(jsonPath("$.soldOut").value(true));
    }

    @Test
    @DisplayName("BO02 최대 수량 라면 99개 주문 (경계값) : 재고 101개")
    void orderMaxQuantity() throws Exception {
        order(doyun, ramen, 99, 495000);
        assertThat(stock(ramen)).isEqualTo(101);
    }

    @Test
    @DisplayName("BO03 담은 다음 재고가 줄어 담은 수량보다 적으면 주문되지 않음, 장바구니에 남음")
    void lowStockAfterAdd() throws Exception {
        addCart(doyun, chair, 3);
        updateProduct(chair, 39000, 2, ProductStatus.SALE);
        place(doyun, form(117000)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("주문할 수 있는 상품이 없습니다."));
        assertThat(cartSize(doyun)).isEqualTo(1);
        assertThat(stock(chair)).isEqualTo(2);
    }

    @Test
    @DisplayName("BO04 담은 다음 품절되면 주문되지 않음")
    void soldOutAfterAdd() throws Exception {
        addCart(doyun, chair, 1);
        updateProduct(chair, 39000, 0, ProductStatus.SALE);
        mockMvc.perform(get("/api/orders/new").with(user(doyun)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("주문할 수 있는 상품이 없습니다."));
    }

    @Test
    @DisplayName("BO05 의자가 판매 중지되면 랜턴만 주문되고 의자는 장바구니에 남음")
    void stopAfterAdd() throws Exception {
        addCart(doyun, chair, 1);
        addCart(doyun, lantern, 1);
        updateProduct(chair, 39000, 20, ProductStatus.STOP);

        mockMvc.perform(get("/api/orders/new").with(user(doyun)))
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.totalPrice").value(27000))
                .andExpect(jsonPath("$.excludedCount").value(1));
        place(doyun, form(27000)).andExpect(status().isCreated());
        assertThat(cartSize(doyun)).isEqualTo(1);
        assertThat(stock(lantern)).isEqualTo(69);
    }

    @Test
    @DisplayName("BO06 주문서를 보는 동안 의자 가격이 45,000원으로 바뀌면 주문되지 않음")
    void priceChanged() throws Exception {
        addCart(doyun, chair, 2);
        updateProduct(chair, 45000, 20, ProductStatus.SALE);
        place(doyun, form(78000)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("주문 금액이 바뀌었습니다. 금액을 다시 확인해 주세요."));
        assertThat(stock(chair)).isEqualTo(20);
        mockMvc.perform(get("/api/orders/new").with(user(doyun))).andExpect(jsonPath("$.totalPrice").value(90000));
    }

    @ParameterizedTest(name = "BO07 확인한 금액 [{0}] -> 400")
    @CsvSource({"1", "0", "-78000", "null"})
    void wrongExpectedTotal(String value) throws Exception {
        addCart(doyun, chair, 2);
        place(doyun, form(value.equals("null") ? null : Long.valueOf(value))).andExpect(status().isBadRequest());
        assertThat(stock(chair)).isEqualTo(20);
    }

    @Test
    @DisplayName("BO08 같은 주문을 두 번 보내면 한 번만 주문됨")
    void placeTwice() throws Exception {
        addCart(doyun, chair, 2);
        place(doyun, form(78000)).andExpect(status().isCreated());
        sync();
        place(doyun, form(78000)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("주문할 수 있는 상품이 없습니다."));
        assertThat(stock(chair)).isEqualTo(18);
    }

    @ParameterizedTest(name = "{0} {1} = [{2}] -> {3}")
    @CsvSource(value = {
            "BO09 | zipcode       | 1234         | 우편번호는 숫자 5자리로 입력해 주세요.",
            "BO10 | zipcode       | 123456       | 우편번호는 숫자 5자리로 입력해 주세요.",
            "BO11 | receiverPhone | 010-12345678 | 전화번호는 010-1234-5678 형식으로 입력해 주세요.",
            "BO12 | receiverName  | '  '         | 받는 사람을 입력해 주세요.",
            "BO13 | address       | ''           | 주소를 입력해 주세요."}, delimiter = '|')
    void wrongInput(String no, String field, String value, String message) throws Exception {
        addCart(doyun, chair, 2);
        Map<String, Object> form = form(78000);
        form.put(field, value);
        place(doyun, form).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$." + field).value(message));
        assertThat(stock(chair)).isEqualTo(20);
    }

    @ParameterizedTest(name = "{0} {1} {2}자 -> 주문됨 {3}")
    @CsvSource({
            "BO14, receiverName, 50, true",
            "BO15, receiverName, 51, false",
            "BO16, addressDetail, 99, true",
            "BO17, addressDetail, 100, false"})
    void inputLength(String no, String field, int length, boolean ok) throws Exception {
        addCart(doyun, chair, 2);
        Map<String, Object> form = form(78000);
        form.put(field, "가".repeat(length));
        place(doyun, form).andExpect(status().is(ok ? 201 : 400));
    }

    // ---------------- 주문 취소 ----------------

    @Test
    @DisplayName("BX01 상품 준비 중에는 취소할 수 있음 (경계값)")
    void cancelPreparing() throws Exception {
        Long orderId = order(doyun, chair, 2, 78000);
        adminAction(orderId, "prepare").andExpect(status().isOk());
        cancel(doyun, orderId).andExpect(status().isOk());
        assertThat(stock(chair)).isEqualTo(20);
    }

    @Test
    @DisplayName("BX02 배송 중에는 취소할 수 없음 (경계값)")
    void cancelShipping() throws Exception {
        Long orderId = order(doyun, chair, 2, 78000);
        adminAction(orderId, "prepare").andExpect(status().isOk());
        ship(orderId, "98765432102").andExpect(status().isOk());
        cancel(doyun, orderId).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("취소할 수 없는 주문입니다. (현재 상태 : 배송 중)"));
        assertThat(stock(chair)).isEqualTo(18);
    }

    @Test
    @DisplayName("BX03 두 번 취소하면 400, 재고는 한 번만 되돌아감")
    void cancelTwice() throws Exception {
        Long orderId = order(doyun, chair, 2, 78000);
        cancel(doyun, orderId).andExpect(status().isOk());
        cancel(doyun, orderId).andExpect(status().isBadRequest());
        assertThat(stock(chair)).isEqualTo(20);
    }

    @Test
    @DisplayName("BX04 김민준이 박도윤의 주문을 취소하면 404")
    void cancelOtherOrder() throws Exception {
        Long orderId = order(doyun, chair, 2, 78000);
        cancel(minjun, orderId).andExpect(status().isNotFound());
        assertThat(stock(chair)).isEqualTo(18);
    }

    @ParameterizedTest(name = "BX05 주문 번호 [{0}] -> {1}")
    @CsvSource({"0, 404", "abc, 400"})
    void wrongOrderId(String orderId, int expected) throws Exception {
        mockMvc.perform(get("/api/orders/" + orderId).with(user(doyun))).andExpect(status().is(expected));
    }

    // ---------------- 관리자 배송 처리 ----------------

    @ParameterizedTest(name = "{0} 운송장 번호 {1} ({2}자리) -> {3}")
    @CsvSource({
            "BG01, 9876543210, 10, 200",
            "BG02, 98765432101234, 14, 200",
            "BG03, 987654321, 9, 400",
            "BG04, 987654321012345, 15, 400",
            "BG05, 98765abcde, 10, 400"})
    void trackingNo(String no, String number, int length, int expected) throws Exception {
        Long orderId = order(doyun, chair, 1, 39000);
        adminAction(orderId, "prepare").andExpect(status().isOk());
        ship(orderId, number).andExpect(status().is(expected));
    }

    @Test
    @DisplayName("BG06 결제 완료에서 바로 발송하면 400")
    void shipBeforePrepare() throws Exception {
        Long orderId = order(doyun, chair, 1, 39000);
        ship(orderId, "98765432103").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("'배송 중'(으)로 바꿀 수 없습니다. (현재 상태 : 결제 완료)"));
    }

    @Test
    @DisplayName("BG07 박도윤과 김민준의 주문에 같은 운송장 번호를 쓰면 400")
    void duplicateTrackingNo() throws Exception {
        Long doyunOrder = order(doyun, chair, 1, 39000);
        Long minjunOrder = order(minjun, chair, 1, 39000);
        adminAction(doyunOrder, "prepare").andExpect(status().isOk());
        adminAction(minjunOrder, "prepare").andExpect(status().isOk());
        ship(doyunOrder, "98765432104").andExpect(status().isOk());
        ship(minjunOrder, "98765432104").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("이미 사용한 운송장 번호입니다."));
    }

    @Test
    @DisplayName("BG08 일반 회원(김민준)이 주문 관리를 사용하면 403")
    void userCannotUseAdmin() throws Exception {
        // 김민준이 관리자로 바뀌어 있으면 이 테스트는 건너뜁니다.
        assumeTrue(minjun.getRole() == Role.USER, "minjun@example.com이 관리자이므로 건너뜁니다.");
        Long orderId = order(doyun, chair, 1, 39000);
        mockMvc.perform(get("/api/admin/orders").with(user(minjun))).andExpect(status().isForbidden());
        mockMvc.perform(post("/api/admin/orders/" + orderId + "/prepare").with(user(minjun)).with(csrf()))
                .andExpect(status().isForbidden());
    }

    @ParameterizedTest(name = "BG09 status=[{0}] -> {1}")
    @CsvSource({"ABC, 400", "'', 200", "SHIPPING, 200"})
    void statusParam(String status, int expected) throws Exception {
        mockMvc.perform(get("/api/admin/orders").with(admin).param("status", status))
                .andExpect(status().is(expected));
    }
}
