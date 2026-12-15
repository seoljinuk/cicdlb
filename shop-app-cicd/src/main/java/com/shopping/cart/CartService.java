// shop-app/src/main/java/com/shopping/cart/CartService.java
package com.shopping.cart;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.shopping.member.MemberRepository;
import com.shopping.product.Product;
import com.shopping.product.ProductService;
import com.shopping.product.ProductStatus;

import lombok.RequiredArgsConstructor;

// 장바구니와 관련된 업무를 처리합니다.
@Service
@RequiredArgsConstructor
@Transactional
public class CartService {

    public static final int MAX_QUANTITY = 99;   // 상품 1개를 담을 수 있는 최대 수량

    private final CartItemRepository cartItemRepository;
    private final MemberRepository memberRepository;
    private final ProductService productService;

    // 회원의 장바구니를 조회합니다.
    @Transactional(readOnly = true)
    public Cart getCart(Long memberId) {
        return new Cart(cartItemRepository.findCart(memberId));
    }

    // 상품을 담습니다. 이미 담은 상품이면 수량만 늘립니다.
    // 없는 상품이나 판매 중지 상품이면 ProductNotFoundException(404)이 발생합니다.
    public void add(Long memberId, Long productId, int quantity) {
        Product product = productService.getProduct(productId);
        CartItem item = cartItemRepository
                .findByMemberMemberIdAndProductProductId(memberId, productId).orElse(null);

        if (item == null) {
            checkQuantity(product, quantity, 0);
            cartItemRepository.save(CartItem.create(memberRepository.getReferenceById(memberId), product, quantity));
        } else {
            checkQuantity(product, quantity, item.getQuantity());
            item.changeQuantity(item.getQuantity() + quantity);
        }
    }

    // 담은 상품의 수량을 바꿉니다. 바뀐 값은 메소드가 끝날 때 자동으로 저장됩니다. (변경 감지)
    public void changeQuantity(Long memberId, Long cartItemId, int quantity) {
        CartItem item = cartItemRepository.findByCartItemIdAndMemberMemberId(cartItemId, memberId)
                .orElseThrow(() -> new CartException("장바구니에 없는 상품입니다."));
        checkQuantity(item.getProduct(), quantity, 0);
        item.changeQuantity(quantity);
    }

    // 담은 상품을 삭제합니다. 이미 삭제되었거나 다른 회원의 것이면 아무 일도 하지 않습니다.
    public void remove(Long memberId, Long cartItemId) {
        cartItemRepository.findByCartItemIdAndMemberMemberId(cartItemId, memberId)
                .ifPresent(cartItemRepository::delete);
    }

    // 수량이 올바른지 검사합니다. already는 이미 담겨 있는 수량입니다.
    private static void checkQuantity(Product product, int quantity, int already) {
        if (product.getStatus() != ProductStatus.SALE) {
            throw new CartException("판매가 중지된 상품입니다.");
        }
        if (product.isSoldOut()) {
            throw new CartException("품절된 상품입니다.");
        }
        if (quantity < 1) {
            throw new CartException("수량은 1개 이상이어야 합니다.");
        }

        String alreadyText = already > 0 ? " (이미 " + already + "개를 담았습니다.)" : "";
        long total = (long) already + quantity;   // int 범위를 넘지 않도록 long으로 더합니다.
        if (total > MAX_QUANTITY) {
            throw new CartException("한 상품은 " + MAX_QUANTITY + "개까지 담을 수 있습니다." + alreadyText);
        }
        if (total > product.getStock()) {
            throw new CartException("재고가 부족합니다. 현재 재고는 " + product.getStock() + "개입니다." + alreadyText);
        }
    }
}
