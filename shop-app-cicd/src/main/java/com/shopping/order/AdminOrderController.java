package com.shopping.order;

import java.util.Map;
import java.util.function.Function;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.shopping.common.PageResponse;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

// 관리자의 주문 관리 데이터를 JSON으로 주고받습니다.
// /api/admin으로 시작하므로 SecurityConfig의 설정에 따라 관리자(ADMIN)만 사용할 수 있습니다.
@RestController
@RequestMapping("/api/admin/orders")
@RequiredArgsConstructor
public class AdminOrderController {

    private final AdminOrderService adminOrderService;

    // 주문 목록 : GET /api/admin/orders?status=SHIPPING&page=1 (status가 없거나 빈 값이면 전체)
    @GetMapping
    public PageResponse<OrderSummary> list(@RequestParam(required = false) OrderStatus status,
                                           @RequestParam(defaultValue = "1") int page) {
        return PageResponse.of(adminOrderService.getOrders(status, page), Function.identity());
    }

    // 주문 상세 : GET /api/admin/orders/{orderId}
    @GetMapping("/{orderId}")
    public OrderDetailResponse detail(@PathVariable Long orderId) {
        return adminOrderService.getOrder(orderId);
    }

    // 상품 준비 시작 : POST /api/admin/orders/{orderId}/prepare
    @PostMapping("/{orderId}/prepare")
    public OrderDetailResponse prepare(@PathVariable Long orderId) {
        return adminOrderService.prepare(orderId);
    }

    // 발송 : POST /api/admin/orders/{orderId}/ship  {"courier": "연습택배", "trackingNo": "1234567890"}
    @PostMapping("/{orderId}/ship")
    public ResponseEntity<?> ship(@PathVariable Long orderId,
                                  @Valid @RequestBody ShipRequest request, BindingResult result) {
        if (result.hasErrors()) {
            return message(HttpStatus.BAD_REQUEST, result.getAllErrors().getFirst().getDefaultMessage());
        }
        return ResponseEntity.ok(adminOrderService.ship(orderId, request));
    }

    // 배송 완료 : POST /api/admin/orders/{orderId}/deliver
    @PostMapping("/{orderId}/deliver")
    public OrderDetailResponse deliver(@PathVariable Long orderId) {
        return adminOrderService.deliver(orderId);
    }

    // 지금 상태에서 할 수 없는 처리, 이미 사용한 운송장 번호 : 400과 안내 문구
    @ExceptionHandler(OrderException.class)
    public ResponseEntity<Map<String, String>> orderError(OrderException e) {
        return message(HttpStatus.BAD_REQUEST, e.getMessage());
    }

    // 없는 주문 : 404와 안내 문구
    @ExceptionHandler(OrderNotFoundException.class)
    public ResponseEntity<Map<String, String>> notFound(OrderNotFoundException e) {
        return message(HttpStatus.NOT_FOUND, e.getMessage());
    }

    // 두 관리자가 동시에 같은 운송장 번호를 저장한 경우 (tracking_no 고유 키 위반) : 409
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, String>> duplicate(DataIntegrityViolationException e) {
        return message(HttpStatus.CONFLICT, "이미 사용한 운송장 번호입니다.");
    }

    private static ResponseEntity<Map<String, String>> message(HttpStatus status, String text) {
        return ResponseEntity.status(status).body(Map.of("message", text));
    }
}
