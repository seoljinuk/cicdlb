package com.shopping.order;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;
import static org.mockito.Mockito.mock;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

import com.shopping.cart.CartItemRepository;
import com.shopping.cart.CartService;
import com.shopping.member.LoginMember;
import com.shopping.member.Member;
import com.shopping.member.MemberRepository;
import com.shopping.product.Product;
import com.shopping.product.ProductRepository;
import com.shopping.product.ProductStatus;

import jakarta.persistence.EntityManager;

// spring_react_04_orders 문서의 테스트 케이스(O : 주문하기, V : 주문 내역, X : 주문 취소, G : 관리자 배송 처리)를 검사합니다.
// 테스트용 회원 2명과 상품을 저장하고, 테스트가 끝나면 자동으로 취소(rollback)됩니다.
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class OrderCaseTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private MemberRepository memberRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private CartItemRepository cartItemRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private DeliveryRepository deliveryRepository;

    @Autowired
    private CartService cartService;

    @Autowired
    private OrderService orderService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private EntityManager entityManager;

    // 관리자로 로그인한 요청입니다. 관리자 API는 로그인 정보를 사용하지 않으므로 권한만 지정합니다.
    private final RequestPostProcessor admin = user("admin-test@example.com").roles("ADMIN");

    private LoginMember me;
    private LoginMember other;

    @BeforeEach
    void setUp() {
        me = saveMember("order-test@example.com");
        other = saveMember("order-other@example.com");
    }

    // ---------------- 준비 ----------------

    private LoginMember saveMember(String email) {
        return new LoginMember(memberRepository.saveAndFlush(
                Member.createUser(email, passwordEncoder.encode("test-pass-1234"), "홍길동", "010-1111-2222")));
    }

    private Long saveProduct(String name, int price, int stock) {
        return productRepository.saveAndFlush(Product.create("ZZTEST " + name, "캠핑", price, stock,
                "설명", null, ProductStatus.SALE)).getProductId();
    }

    // 변경한 내용을 데이터베이스에 보내고, 다음 조회는 데이터베이스에서 다시 읽도록 합니다.
    private void sync() {
        entityManager.flush();
        entityManager.clear();
    }

    private void addCart(LoginMember member, Long productId, int quantity) {
        cartService.add(member.getMemberId(), productId, quantity);
        sync();
    }

    // 장바구니에 의자(39,000원) 2개를 담고 의자의 상품 번호를 돌려줍니다. 합계는 78,000원입니다.
    private Long prepareCart(LoginMember member) {
        Long chair = saveProduct("의자", 39000, 20);
        addCart(member, chair, 2);
        return chair;
    }

    // 주문 요청의 기본 값입니다. 테스트마다 필요한 값만 바꾸어 사용합니다.
    private Map<String, Object> form(Object expectedTotal) {
        Map<String, Object> form = new LinkedHashMap<>();
        form.put("receiverName", "홍길동");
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
            if (value instanceof String text) {
                json.append('"').append(text.replace("\\", "\\\\").replace("\"", "\\\"")).append('"');
            } else {
                json.append(value);
            }
        }
        return json.append('}').toString();
    }

    // POST /api/orders
    private ResultActions place(LoginMember member, Map<String, Object> form) throws Exception {
        return mockMvc.perform(post("/api/orders").with(user(member)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(json(form)));
    }

    // 장바구니에 담고 주문한 다음 주문 번호를 돌려줍니다.
    private Long order(LoginMember member, Long productId, int quantity) {
        addCart(member, productId, quantity);
        long total = cartService.getCart(member.getMemberId()).getTotalPrice();
        Long orderId = orderService.place(member.getMemberId(), new OrderRequest(
                "홍길동", "010-1234-5678", "12345", "서울시 강남구", "101호", false, total));
        sync();
        return orderId;
    }

    // POST /api/admin/orders/{orderId}/{action}
    private ResultActions adminAction(Long orderId, String action) throws Exception {
        return mockMvc.perform(post("/api/admin/orders/" + orderId + "/" + action).with(admin).with(csrf()));
    }

    // POST /api/admin/orders/{orderId}/ship
    private ResultActions ship(Long orderId, String courier, String trackingNo) throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("courier", courier);
        body.put("trackingNo", trackingNo);
        return mockMvc.perform(post("/api/admin/orders/" + orderId + "/ship").with(admin).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(json(body)));
    }

    // 다른 운송장 번호와 겹치지 않도록 9로 시작하는 임의의 숫자를 만듭니다.
    private static String trackingNo(int length) {
        StringBuilder number = new StringBuilder("9");
        while (number.length() < length) {
            number.append(ThreadLocalRandom.current().nextInt(10));
        }
        return number.toString();
    }

    private int stock(Long productId) {
        sync();
        return productRepository.findById(productId).orElseThrow().getStock();
    }

    private long orderCount(LoginMember member) {
        sync();
        return orderRepository.findByMemberMemberId(member.getMemberId(), Pageable.unpaged()).getTotalElements();
    }

    private Order latestOrder(LoginMember member) {
        sync();
        return orderRepository.findByMemberMemberId(member.getMemberId(),
                PageRequest.of(0, 1, Sort.by("orderId").descending())).getContent().getFirst();
    }

    private int cartSize(LoginMember member) {
        sync();
        return cartItemRepository.findCart(member.getMemberId()).size();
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

    // 주문의 상태를 바꿉니다. (상태별 테스트를 준비할 때 사용)
    private void setStatus(Long orderId, OrderStatus status) {
        sync();
        entityManager.createQuery("update Order o set o.status = :status where o.orderId = :id")
                .setParameter("status", status).setParameter("id", orderId)
                .executeUpdate();
        entityManager.clear();
    }

    // ---------------- 주문하기 ----------------

    @Test
    @DisplayName("O01 주문서에 상품, 금액, 회원의 이름과 전화번호 표시")
    void orderForm() throws Exception {
        prepareCart(me);
        mockMvc.perform(get("/api/orders/new").with(user(me)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].totalPrice").value(78000))
                .andExpect(jsonPath("$.totalPrice").value(78000))
                .andExpect(jsonPath("$.receiverName").value("홍길동"))
                .andExpect(jsonPath("$.receiverPhone").value("010-1111-2222"));
    }

    @Test
    @DisplayName("O02 주문하면 201과 주문 번호, 주문·주문 상품·배송 저장")
    void placeOrder() throws Exception {
        prepareCart(me);
        place(me, form(78000)).andExpect(status().isCreated())
                .andExpect(jsonPath("$.orderId").value(notNullValue()))
                .andExpect(jsonPath("$.message").value("주문이 완료되었습니다."));

        Order order = latestOrder(me);
        assertThat(order.getStatus()).isEqualTo(OrderStatus.PAID);
        assertThat(order.getTotalPrice()).isEqualTo(78000);
        assertThat(order.getItems()).hasSize(1);
        assertThat(deliveryRepository.findByOrderOrderId(order.getOrderId()).orElseThrow().getStatus())
                .isEqualTo(DeliveryStatus.READY);
    }

    @Test
    @DisplayName("O03 주문하면 재고가 줄고 장바구니에서 삭제")
    void stockAndCart() throws Exception {
        Long chair = saveProduct("의자", 39000, 20);
        addCart(me, chair, 3);
        place(me, form(117000)).andExpect(status().isCreated());
        assertThat(stock(chair)).isEqualTo(17);
        assertThat(cartSize(me)).isZero();
    }

    @Test
    @DisplayName("O04 여러 상품을 주문하면 주문 1건, 상품 2종류, 93,000원")
    void severalProducts() throws Exception {
        addCart(me, saveProduct("의자", 39000, 20), 2);
        addCart(me, saveProduct("컵", 5000, 20), 3);
        place(me, form(93000)).andExpect(status().isCreated());
        Order order = latestOrder(me);
        assertThat(order.getItems()).hasSize(2);
        assertThat(order.getTotalPrice()).isEqualTo(93000);
    }

    @Test
    @DisplayName("O05 재고를 모두 주문하면 재고 0개 (경계값)")
    void orderAllStock() throws Exception {
        Long product = saveProduct("의자", 1000, 5);
        addCart(me, product, 5);
        place(me, form(5000)).andExpect(status().isCreated());
        assertThat(stock(product)).isZero();
    }

    @Test
    @DisplayName("O06 주문할 수 없는 상품은 장바구니에 남음")
    void partOfCart() throws Exception {
        Long chair = saveProduct("의자", 39000, 20);
        Long stop = saveProduct("중지", 1000, 20);
        addCart(me, chair, 1);
        addCart(me, stop, 1);
        updateProduct(stop, 1000, 20, ProductStatus.STOP);

        mockMvc.perform(get("/api/orders/new").with(user(me)))
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.excludedCount").value(1));
        place(me, form(39000)).andExpect(status().isCreated());
        assertThat(latestOrder(me).getItems()).hasSize(1);
        assertThat(cartSize(me)).isEqualTo(1);
    }

    @Test
    @DisplayName("O07 빈 장바구니는 주문서와 주문 모두 400")
    void emptyCart() throws Exception {
        mockMvc.perform(get("/api/orders/new").with(user(me)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("주문할 수 있는 상품이 없습니다."));
        place(me, form(0)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("주문할 수 있는 상품이 없습니다."));
    }

    @Test
    @DisplayName("O08 주문서를 보는 동안 가격이 바뀌면 주문되지 않음")
    void priceChanged() throws Exception {
        Long chair = prepareCart(me);
        updateProduct(chair, 45000, 20, ProductStatus.SALE);
        place(me, form(78000)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("주문 금액이 바뀌었습니다. 금액을 다시 확인해 주세요."));
        assertThat(orderCount(me)).isZero();
        // 다시 주문서를 받으면 바뀐 금액이 보입니다.
        mockMvc.perform(get("/api/orders/new").with(user(me))).andExpect(jsonPath("$.totalPrice").value(90000));
    }

    @ParameterizedTest(name = "O09 확인한 금액 [{0}] -> 주문되지 않음")
    @CsvSource({"1", "0", "-39000", "null", "abc"})
    void wrongExpectedTotal(String value) throws Exception {
        prepareCart(me);
        Object expected = switch (value) {
            case "null" -> null;
            case "abc" -> "abc";
            default -> Long.parseLong(value);
        };
        place(me, form(expected)).andExpect(status().isBadRequest());
        assertThat(orderCount(me)).isZero();
    }

    @Test
    @DisplayName("O10 재고가 1개인 상품을 두 회원이 주문하면 한 회원만 성공")
    void lastStock() throws Exception {
        Long product = saveProduct("마지막 1개", 1000, 1);
        addCart(me, product, 1);
        addCart(other, product, 1);
        place(me, form(1000)).andExpect(status().isCreated());
        sync();   // 다른 회원의 요청이므로 데이터베이스에서 다시 읽게 합니다.
        place(other, form(1000)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("주문할 수 있는 상품이 없습니다."));
        assertThat(stock(product)).isZero();
        assertThat(orderCount(other)).isZero();
    }

    @Test
    @DisplayName("O11 판매 중지 상품만 담겨 있으면 주문되지 않음")
    void stopOnly() throws Exception {
        Long stop = saveProduct("중지", 1000, 20);
        addCart(me, stop, 1);
        updateProduct(stop, 1000, 20, ProductStatus.STOP);
        place(me, form(1000)).andExpect(status().isBadRequest());
        assertThat(stock(stop)).isEqualTo(20);
    }

    @Test
    @DisplayName("O12 주문을 두 번 보내도 한 번만 주문됨")
    void placeTwice() throws Exception {
        Long chair = prepareCart(me);
        place(me, form(78000)).andExpect(status().isCreated());
        place(me, form(78000)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("주문할 수 있는 상품이 없습니다."));
        assertThat(orderCount(me)).isEqualTo(1);
        assertThat(stock(chair)).isEqualTo(18);
    }

    @ParameterizedTest(name = "{0} {1} = [{2}] -> {3}")
    @CsvSource(value = {
            "O13 | receiverName  | '   '       | 받는 사람을 입력해 주세요.",
            "O14 | receiverPhone | ''          | 전화번호를 입력해 주세요.",
            "O15 | receiverPhone | 01011112222 | 전화번호는 010-1234-5678 형식으로 입력해 주세요.",
            "O16 | zipcode       | 1234        | 우편번호는 숫자 5자리로 입력해 주세요.",
            "O17 | zipcode       | 123456      | 우편번호는 숫자 5자리로 입력해 주세요.",
            "O18 | zipcode       | abcde       | 우편번호는 숫자 5자리로 입력해 주세요.",
            "O19 | address       | ''          | 주소를 입력해 주세요."}, delimiter = '|')
    void wrongInput(String no, String field, String value, String message) throws Exception {
        prepareCart(me);
        Map<String, Object> form = form(78000);
        form.put(field, value);
        place(me, form).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$." + field).value(message));
        assertThat(orderCount(me)).isZero();
    }

    @ParameterizedTest(name = "{0} {1} {2}자 -> 주문됨 {3}")
    @CsvSource({
            "O20, receiverName, 50, true",
            "O21, receiverName, 51, false",
            "O22, address, 200, true",
            "O23, address, 201, false",
            "O24, addressDetail, 99, true",
            "O25, addressDetail, 100, false"})
    void inputLength(String no, String field, int length, boolean ok) throws Exception {
        prepareCart(me);
        Map<String, Object> form = form(78000);
        form.put(field, "가".repeat(length));
        if (ok) {
            place(me, form).andExpect(status().isCreated());
        } else {
            place(me, form).andExpect(status().isBadRequest()).andExpect(jsonPath("$." + field).exists());
        }
    }

    @Test
    @DisplayName("O26 주소 200자와 상세 주소 99자를 합치면 300자로 저장")
    void fullAddress() throws Exception {
        prepareCart(me);
        Map<String, Object> form = form(78000);
        form.put("address", "가".repeat(200));
        form.put("addressDetail", "나".repeat(99));
        place(me, form).andExpect(status().isCreated());
        assertThat(latestOrder(me).getAddress()).hasSize(300);
    }

    @ParameterizedTest(name = "O27 전화번호 {0} -> 주문됨")
    @CsvSource({"02-123-4567", "031-1234-5678", "010-123-4567"})
    void phoneFormats(String phone) throws Exception {
        prepareCart(me);
        Map<String, Object> form = form(78000);
        form.put("receiverPhone", phone);
        place(me, form).andExpect(status().isCreated());
    }

    @Test
    @DisplayName("O28 [다음에도 이 주소 사용]을 선택하면 다음 주문서에 주소 표시")
    void saveAddress() throws Exception {
        Long chair = prepareCart(me);
        Map<String, Object> form = form(78000);
        form.put("saveAddress", true);
        place(me, form).andExpect(status().isCreated());

        addCart(me, chair, 1);
        mockMvc.perform(get("/api/orders/new").with(user(me)))
                .andExpect(jsonPath("$.zipcode").value("12345"))
                .andExpect(jsonPath("$.address").value("서울시 강남구 테헤란로 1"))
                .andExpect(jsonPath("$.addressDetail").value("101호"));
    }

    @Test
    @DisplayName("O29 [다음에도 이 주소 사용]을 선택하지 않으면 회원 정보가 바뀌지 않음")
    void notSaveAddress() throws Exception {
        prepareCart(me);
        place(me, form(78000)).andExpect(status().isCreated());
        sync();
        assertThat(memberRepository.findById(me.getMemberId()).orElseThrow().getZipcode()).isNull();
    }

    @Test
    @DisplayName("O30 같은 상품을 담은 다른 회원의 장바구니는 주문되지 않음")
    void otherCart() throws Exception {
        Long chair = prepareCart(me);
        addCart(other, chair, 1);
        place(me, form(78000)).andExpect(status().isCreated());
        assertThat(cartSize(other)).isEqualTo(1);
        assertThat(stock(chair)).isEqualTo(18);
    }

    @Test
    @DisplayName("O31 로그인하지 않고 조회하면 401")
    void viewWithoutLogin() throws Exception {
        mockMvc.perform(get("/api/orders")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/orders/new")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/orders/1")).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("O32 로그인하지 않고 주문, 취소하면 401")
    void changeWithoutLogin() throws Exception {
        mockMvc.perform(post("/api/orders").with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(json(form(1000))))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/orders/1/cancel").with(csrf())).andExpect(status().isUnauthorized());
    }

    // ---------------- 주문 내역 ----------------

    @Test
    @DisplayName("V01 주문이 없으면 빈 목록")
    void noOrders() throws Exception {
        mockMvc.perform(get("/api/orders").with(user(me)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(0))
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    @DisplayName("V02 상품 3종류의 주문은 '첫 상품 외 2종류'로 표시")
    void title() throws Exception {
        addCart(me, saveProduct("의자", 1000, 10), 1);
        addCart(me, saveProduct("컵", 1000, 10), 1);
        addCart(me, saveProduct("접시", 1000, 10), 1);
        place(me, form(3000)).andExpect(status().isCreated());
        mockMvc.perform(get("/api/orders").with(user(me)))
                .andExpect(jsonPath("$.content[0].title").value("ZZTEST 의자 외 2종류"));
    }

    @Test
    @DisplayName("V03 주문 11건은 1페이지 10건(최신순), 2페이지 1건 (경계값)")
    void paging() throws Exception {
        Long chair = saveProduct("의자", 1000, 20);
        Long first = order(me, chair, 1);
        Long last = first;
        for (int i = 2; i <= 11; i++) {
            last = order(me, chair, 1);
        }
        mockMvc.perform(get("/api/orders").with(user(me)).param("page", "1"))
                .andExpect(jsonPath("$.content.length()").value(10))
                .andExpect(jsonPath("$.content[0].orderId").value(last))
                .andExpect(jsonPath("$.totalPages").value(2));
        mockMvc.perform(get("/api/orders").with(user(me)).param("page", "2"))
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].orderId").value(first));
    }

    @Test
    @DisplayName("V04 주문 상세에 상품, 금액, 주소, 배송 준비 표시")
    void detail() throws Exception {
        Long orderId = order(me, saveProduct("의자", 39000, 20), 2);
        mockMvc.perform(get("/api/orders/" + orderId).with(user(me)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].name").value("ZZTEST 의자"))
                .andExpect(jsonPath("$.items[0].totalPrice").value(78000))
                .andExpect(jsonPath("$.totalPrice").value(78000))
                .andExpect(jsonPath("$.address").value("서울시 강남구 101호"))
                .andExpect(jsonPath("$.statusLabel").value("결제 완료"))
                .andExpect(jsonPath("$.cancelable").value(true))
                .andExpect(jsonPath("$.delivery.statusLabel").value("배송 준비"));
    }

    @Test
    @DisplayName("V05 주문한 다음 가격이 바뀌어도 주문 당시 가격 유지")
    void pricePreserved() throws Exception {
        Long chair = saveProduct("의자", 39000, 20);
        Long orderId = order(me, chair, 2);
        updateProduct(chair, 99000, 20, ProductStatus.SALE);
        mockMvc.perform(get("/api/orders/" + orderId).with(user(me)))
                .andExpect(jsonPath("$.items[0].price").value(39000))
                .andExpect(jsonPath("$.totalPrice").value(78000));
    }

    @Test
    @DisplayName("V06 다른 회원의 주문은 목록에 없고 상세는 404")
    void otherOrder() throws Exception {
        Long orderId = order(other, saveProduct("의자", 1000, 20), 1);
        mockMvc.perform(get("/api/orders").with(user(me))).andExpect(jsonPath("$.totalElements").value(0));
        mockMvc.perform(get("/api/orders/" + orderId).with(user(me)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("주문을 찾을 수 없습니다."));
    }

    @ParameterizedTest(name = "{0} 주문 번호 {1} -> {2}")
    @CsvSource({"V07, 0, 404", "V08, abc, 400"})
    void wrongOrderId(String no, String orderId, int expected) throws Exception {
        mockMvc.perform(get("/api/orders/" + orderId).with(user(me))).andExpect(status().is(expected));
    }

    @ParameterizedTest(name = "V09 page={0} -> 오류 없이 1페이지")
    @CsvSource({"0", "-5", "99", "2147483647"})
    void wrongPage(String page) throws Exception {
        order(me, saveProduct("의자", 1000, 20), 1);
        mockMvc.perform(get("/api/orders").with(user(me)).param("page", page))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(1));
    }

    @Test
    @DisplayName("V10 받는 사람의 스크립트는 글자 그대로 보냄 (React가 글자로 출력)")
    void scriptName() throws Exception {
        prepareCart(me);
        Map<String, Object> form = form(78000);
        form.put("receiverName", "<script>alert(1)</script>");
        place(me, form).andExpect(status().isCreated());
        mockMvc.perform(get("/api/orders/" + latestOrder(me).getOrderId()).with(user(me)))
                .andExpect(jsonPath("$.receiverName").value("<script>alert(1)</script>"));
    }

    // ---------------- 주문 취소 ----------------

    @Test
    @DisplayName("X01 주문을 취소하면 주문과 배송이 취소되고 재고가 되돌아감")
    void cancel() throws Exception {
        Long chair = saveProduct("의자", 39000, 20);
        Long orderId = order(me, chair, 3);
        assertThat(stock(chair)).isEqualTo(17);

        mockMvc.perform(post("/api/orders/" + orderId + "/cancel").with(user(me)).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELED"))
                .andExpect(jsonPath("$.cancelable").value(false))
                .andExpect(jsonPath("$.delivery.status").value("CANCELED"));
        assertThat(stock(chair)).isEqualTo(20);
    }

    @Test
    @DisplayName("X02 두 번 취소하면 400, 재고는 한 번만 되돌아감")
    void cancelTwice() throws Exception {
        Long chair = saveProduct("의자", 39000, 20);
        Long orderId = order(me, chair, 3);
        mockMvc.perform(post("/api/orders/" + orderId + "/cancel").with(user(me)).with(csrf()))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/orders/" + orderId + "/cancel").with(user(me)).with(csrf()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("취소할 수 없는 주문입니다. (현재 상태 : 취소됨)"));
        assertThat(stock(chair)).isEqualTo(20);
    }

    @ParameterizedTest(name = "X03 {0} 상태에서 취소 -> {1}")
    @CsvSource({"PAID, 200", "PREPARING, 200", "SHIPPING, 400", "DELIVERED, 400", "CANCELED, 400"})
    void cancelByStatus(OrderStatus status, int expected) throws Exception {
        Long orderId = order(me, saveProduct("의자", 1000, 20), 1);
        setStatus(orderId, status);
        mockMvc.perform(post("/api/orders/" + orderId + "/cancel").with(user(me)).with(csrf()))
                .andExpect(status().is(expected));
    }

    @ParameterizedTest(name = "X04 {0} 상태의 취소 가능 여부 {1}")
    @CsvSource({"PAID, true", "SHIPPING, false"})
    void cancelable(OrderStatus status, boolean expected) throws Exception {
        Long orderId = order(me, saveProduct("의자", 1000, 20), 1);
        setStatus(orderId, status);
        mockMvc.perform(get("/api/orders/" + orderId).with(user(me)))
                .andExpect(jsonPath("$.cancelable").value(expected));
    }

    @Test
    @DisplayName("X05 다른 회원의 주문을 취소하면 404, 취소되지 않음")
    void cancelOtherOrder() throws Exception {
        Long orderId = order(other, saveProduct("의자", 1000, 20), 1);
        mockMvc.perform(post("/api/orders/" + orderId + "/cancel").with(user(me)).with(csrf()))
                .andExpect(status().isNotFound());
        sync();
        assertThat(orderRepository.findById(orderId).orElseThrow().getStatus()).isEqualTo(OrderStatus.PAID);
    }

    @Test
    @DisplayName("X06 없는 주문을 취소하면 404")
    void cancelNoOrder() throws Exception {
        mockMvc.perform(post("/api/orders/0/cancel").with(user(me)).with(csrf())).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("X07 CSRF 토큰 없이 취소하면 403")
    void cancelWithoutCsrf() throws Exception {
        Long orderId = order(me, saveProduct("의자", 1000, 20), 1);
        mockMvc.perform(post("/api/orders/" + orderId + "/cancel").with(user(me))).andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("X08 판매 중지된 상품의 주문을 취소해도 재고가 되돌아감")
    void cancelStopProduct() throws Exception {
        Long chair = saveProduct("의자", 1000, 20);
        Long orderId = order(me, chair, 3);
        updateProduct(chair, 1000, 17, ProductStatus.STOP);
        mockMvc.perform(post("/api/orders/" + orderId + "/cancel").with(user(me)).with(csrf()))
                .andExpect(status().isOk());
        assertThat(stock(chair)).isEqualTo(20);
    }

    // ---------------- 관리자 배송 처리 ----------------

    @Test
    @DisplayName("G01 상품 준비 -> 발송 -> 배송 완료 순서로 처리")
    void shippingFlow() throws Exception {
        Long orderId = order(me, saveProduct("의자", 1000, 20), 1);
        String number = trackingNo(12);

        adminAction(orderId, "prepare").andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PREPARING"));
        ship(orderId, "연습택배", number).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SHIPPING"))
                .andExpect(jsonPath("$.delivery.trackingNo").value(number))
                .andExpect(jsonPath("$.delivery.shippedAt").value(notNullValue()));
        adminAction(orderId, "deliver").andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DELIVERED"))
                .andExpect(jsonPath("$.delivery.status").value("DELIVERED"))
                .andExpect(jsonPath("$.delivery.deliveredAt").value(notNullValue()));
    }

    @ParameterizedTest(name = "{0} {1} 상태에서 {2} -> 400")
    @CsvSource({
            "G02, PAID, ship",
            "G03, PAID, deliver",
            "G04, PREPARING, prepare",
            "G05, PREPARING, deliver",
            "G06, SHIPPING, ship",
            "G07, DELIVERED, deliver",
            "G08, CANCELED, prepare",
            "G09, CANCELED, ship"})
    void wrongStep(String no, OrderStatus status, String action) throws Exception {
        Long orderId = order(me, saveProduct("의자", 1000, 20), 1);
        setStatus(orderId, status);
        ResultActions result = action.equals("ship")
                ? ship(orderId, "연습택배", trackingNo(12))
                : adminAction(orderId, action);
        result.andExpect(status().isBadRequest());
        sync();
        assertThat(orderRepository.findById(orderId).orElseThrow().getStatus()).isEqualTo(status);
    }

    @ParameterizedTest(name = "{0} 운송장 번호 {1}자리 -> {2}")
    @CsvSource({"G10, 10, 200", "G11, 14, 200", "G12, 9, 400", "G13, 15, 400"})
    void trackingNoLength(String no, int length, int expected) throws Exception {
        Long orderId = order(me, saveProduct("의자", 1000, 20), 1);
        setStatus(orderId, OrderStatus.PREPARING);
        ship(orderId, "연습택배", trackingNo(length)).andExpect(status().is(expected));
    }

    @ParameterizedTest(name = "{0} 택배사 [{1}], 운송장 번호 [{2}] -> {3}")
    @CsvSource(value = {
            "G14 | 연습택배 | 12345abcde | 운송장 번호는 숫자 10자리 이상 14자리 이하로 입력해 주세요.",
            "G15 | 연습택배 |            | 운송장 번호를 입력해 주세요.",
            "G16 | '  '     | 1234567890 | 택배사를 입력해 주세요."}, delimiter = '|')
    void wrongShipInput(String no, String courier, String number, String message) throws Exception {
        Long orderId = order(me, saveProduct("의자", 1000, 20), 1);
        setStatus(orderId, OrderStatus.PREPARING);
        ship(orderId, courier, number).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(message));
    }

    @Test
    @DisplayName("G17 이미 사용한 운송장 번호는 400")
    void duplicateTrackingNo() throws Exception {
        Long chair = saveProduct("의자", 1000, 20);
        Long first = order(me, chair, 1);
        Long second = order(me, chair, 1);
        setStatus(first, OrderStatus.PREPARING);
        setStatus(second, OrderStatus.PREPARING);
        String number = trackingNo(12);

        ship(first, "연습택배", number).andExpect(status().isOk());
        ship(second, "연습택배", number).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("이미 사용한 운송장 번호입니다."));
    }

    @Test
    @DisplayName("G18 동시에 같은 운송장 번호가 저장되면 409와 안내 문구")
    void duplicateAtSameTime() {
        // 두 관리자가 동시에 저장하는 상황은 만들기 어려우므로, 오류 처리 메소드를 직접 호출합니다.
        ResponseEntity<Map<String, String>> response = new AdminOrderController(mock(AdminOrderService.class))
                .duplicate(new DataIntegrityViolationException("중복"));
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody()).containsEntry("message", "이미 사용한 운송장 번호입니다.");
    }

    @Test
    @DisplayName("G19 주문 관리 목록 : 전체는 모든 회원의 주문, SHIPPING은 배송 중인 주문만")
    void adminList() throws Exception {
        Long chair = saveProduct("의자", 1000, 20);
        Long mine = order(me, chair, 1);
        Long others = order(other, chair, 1);
        setStatus(others, OrderStatus.SHIPPING);

        mockMvc.perform(get("/api/admin/orders").with(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].orderId").value(others))
                .andExpect(jsonPath("$.content[1].orderId").value(mine));
        mockMvc.perform(get("/api/admin/orders").with(admin).param("status", "SHIPPING"))
                .andExpect(jsonPath("$.content[*].status", everyItem(is("SHIPPING"))))
                .andExpect(jsonPath("$.content[*].orderId", hasItem(others.intValue())))
                .andExpect(jsonPath("$.content[*].orderId", not(hasItem(mine.intValue()))));
    }

    @Test
    @DisplayName("G21 일반 회원이 주문 관리를 사용하면 403")
    void userCannotUseAdmin() throws Exception {
        Long orderId = order(me, saveProduct("의자", 1000, 20), 1);
        mockMvc.perform(get("/api/admin/orders").with(user(me))).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/admin/orders/" + orderId).with(user(me))).andExpect(status().isForbidden());
        mockMvc.perform(post("/api/admin/orders/" + orderId + "/prepare").with(user(me)).with(csrf()))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("G22 로그인하지 않고 주문 관리를 사용하면 401")
    void adminWithoutLogin() throws Exception {
        mockMvc.perform(get("/api/admin/orders")).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("G24 없는 주문 번호는 404")
    void adminNoOrder() throws Exception {
        mockMvc.perform(get("/api/admin/orders/0").with(admin)).andExpect(status().isNotFound());
        adminAction(0L, "prepare").andExpect(status().isNotFound());
    }

    @ParameterizedTest(name = "{0} status=[{1}] -> {2}")
    @CsvSource({"G25, ABC, 400", "G26, '', 200"})
    void adminStatusParam(String no, String status, int expected) throws Exception {
        mockMvc.perform(get("/api/admin/orders").with(admin).param("status", status))
                .andExpect(status().is(expected));
    }

    @Test
    @DisplayName("G27 아주 큰 페이지 번호도 오류 없이 표시")
    void adminBigPage() throws Exception {
        mockMvc.perform(get("/api/admin/orders").with(admin).param("page", "2147483647"))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("G28 고객이 먼저 취소한 주문은 발송되지 않음")
    void shipCanceledByCustomer() throws Exception {
        Long orderId = order(me, saveProduct("의자", 1000, 20), 1);
        adminAction(orderId, "prepare").andExpect(status().isOk());
        mockMvc.perform(post("/api/orders/" + orderId + "/cancel").with(user(me)).with(csrf()))
                .andExpect(status().isOk());
        ship(orderId, "연습택배", trackingNo(12)).andExpect(status().isBadRequest());
        sync();
        assertThat(deliveryRepository.findByOrderOrderId(orderId).orElseThrow().getStatus())
                .isEqualTo(DeliveryStatus.CANCELED);
    }
}
