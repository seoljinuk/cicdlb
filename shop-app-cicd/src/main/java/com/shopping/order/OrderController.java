package com.shopping.order;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.shopping.common.PageResponse;
import com.shopping.member.LoginMember;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

// 고객의 주문 데이터를 JSON으로 주고받습니다. 로그인한 회원만 사용할 수 있습니다.
// 회원 번호는 요청에서 받지 않고, 로그인 정보(LoginMember)에서 꺼내어 사용합니다.
@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    // 주문서 : GET /api/orders/new
    @GetMapping("/new")
    public OrderFormResponse form(@AuthenticationPrincipal LoginMember loginMember) {
        return orderService.getForm(loginMember.getMemberId());
    }

    // 주문하기 : POST /api/orders
    // 201(성공, 주문 번호), 400(입력 값 오류는 항목별 문구, 그 밖의 문제는 message)
    @PostMapping
    public ResponseEntity<Map<String, Object>> place(@AuthenticationPrincipal LoginMember loginMember,
                                                     @Valid @RequestBody OrderRequest request,
                                                     BindingResult result) {
        if (result.hasErrors()) {
            return ResponseEntity.badRequest().body(toErrors(result));
        }
        Long orderId = orderService.place(loginMember.getMemberId(), request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Map.<String, Object>of("orderId", orderId, "message", "주문이 완료되었습니다."));
    }

    // 주문 목록 : GET /api/orders?page=1
    @GetMapping
    public PageResponse<OrderSummary> list(@AuthenticationPrincipal LoginMember loginMember,
                                           @RequestParam(defaultValue = "1") int page) {
        return PageResponse.of(orderService.getOrders(loginMember.getMemberId(), page), Function.identity());
    }

    // 주문 상세 : GET /api/orders/{orderId}
    @GetMapping("/{orderId}")
    public OrderDetailResponse detail(@AuthenticationPrincipal LoginMember loginMember,
                                      @PathVariable Long orderId) {
        return orderService.getOrder(loginMember.getMemberId(), orderId);
    }

    // 주문 취소 : POST /api/orders/{orderId}/cancel
    @PostMapping("/{orderId}/cancel")
    public OrderDetailResponse cancel(@AuthenticationPrincipal LoginMember loginMember,
                                      @PathVariable Long orderId) {
        return orderService.cancel(loginMember.getMemberId(), orderId);
    }

    // 주문할 수 없음, 금액 변경, 재고 부족, 취소할 수 없음 : 400과 안내 문구
    @ExceptionHandler(OrderException.class)
    public ResponseEntity<Map<String, String>> orderError(OrderException e) {
        return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
    }

    // 없는 주문, 다른 회원의 주문 : 404와 안내 문구
    @ExceptionHandler(OrderNotFoundException.class)
    public ResponseEntity<Map<String, String>> notFound(OrderNotFoundException e) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", e.getMessage()));
    }

    // 항목 이름과 오류 문구를 담습니다. 한 항목에 오류가 여러 개이면 첫 번째 문구만 담습니다.
    private static Map<String, Object> toErrors(BindingResult result) {
        Map<String, Object> errors = new LinkedHashMap<>();
        for (FieldError error : result.getFieldErrors()) {
            errors.putIfAbsent(error.getField(), error.getDefaultMessage());
        }
        return errors;
    }
}
