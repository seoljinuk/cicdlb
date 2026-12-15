// shop-app/src/main/java/com/shopping/cart/CartController.java
package com.shopping.cart;

import java.util.Map;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.shopping.member.LoginMember;
import com.shopping.product.ProductNotFoundException;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

// 장바구니 데이터를 JSON으로 주고받습니다. 로그인한 회원만 사용할 수 있습니다.
// 회원 번호는 요청에서 받지 않고, 로그인 정보(LoginMember)에서 꺼내어 사용합니다.
@RestController
@RequestMapping("/api/cart")
@RequiredArgsConstructor
public class CartController {

    private final CartService cartService;

    // 장바구니 조회 : GET /api/cart
    @GetMapping
    public CartResponse cart(@AuthenticationPrincipal LoginMember loginMember) {
        return CartResponse.from(cartService.getCart(loginMember.getMemberId()));
    }

    // 상품 담기 : POST /api/cart/items  {"productId": 1, "quantity": 2}
    @PostMapping("/items")
    public ResponseEntity<Map<String, String>> add(@AuthenticationPrincipal LoginMember loginMember,
                                                   @Valid @RequestBody CartAddRequest request) {
        try {
            cartService.add(loginMember.getMemberId(), request.productId(), request.quantity());
        } catch (DataIntegrityViolationException e) {
            // 버튼을 동시에 두 번 눌러서 같은 상품이 중복으로 저장되려고 한 경우입니다.
            return message(HttpStatus.CONFLICT, "장바구니에 담지 못했습니다. 다시 시도해 주세요.");
        }
        return message(HttpStatus.CREATED, "장바구니에 담았습니다.");
    }

    // 수량 변경 : PATCH /api/cart/items/{cartItemId}  {"quantity": 3}
    // 바뀐 장바구니 전체를 보내므로 React는 다시 조회하지 않아도 됩니다.
    @PatchMapping("/items/{cartItemId}")
    public CartResponse changeQuantity(@AuthenticationPrincipal LoginMember loginMember,
                                       @PathVariable Long cartItemId,
                                       @Valid @RequestBody CartQuantityRequest request) {
        cartService.changeQuantity(loginMember.getMemberId(), cartItemId, request.quantity());
        return cart(loginMember);
    }

    // 삭제 : DELETE /api/cart/items/{cartItemId}
    @DeleteMapping("/items/{cartItemId}")
    public CartResponse remove(@AuthenticationPrincipal LoginMember loginMember,
                               @PathVariable Long cartItemId) {
        cartService.remove(loginMember.getMemberId(), cartItemId);
        return cart(loginMember);
    }

    // 수량, 재고 문제 : 400과 안내 문구
    @ExceptionHandler(CartException.class)
    public ResponseEntity<Map<String, String>> cartError(CartException e) {
        return message(HttpStatus.BAD_REQUEST, e.getMessage());
    }

    // 없는 상품, 판매 중지 상품 : 404와 안내 문구
    @ExceptionHandler(ProductNotFoundException.class)
    public ResponseEntity<Map<String, String>> notFound(ProductNotFoundException e) {
        return message(HttpStatus.NOT_FOUND, e.getMessage());
    }

    // 상품 번호나 수량이 비어 있음 (@NotNull) : 400과 첫 번째 안내 문구
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, String>> invalid(MethodArgumentNotValidException e) {
        FieldError error = e.getBindingResult().getFieldError();
        String text = error != null ? error.getDefaultMessage() : "입력 값이 올바르지 않습니다.";
        return message(HttpStatus.BAD_REQUEST, text);
    }

    private static ResponseEntity<Map<String, String>> message(HttpStatus status, String text) {
        return ResponseEntity.status(status).body(Map.of("message", text));
    }
}
