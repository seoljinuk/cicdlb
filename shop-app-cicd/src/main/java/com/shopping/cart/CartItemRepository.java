// shop-app/src/main/java/com/shopping/cart/CartItemRepository.java
package com.shopping.cart;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

// cart_items 테이블에서 장바구니를 저장하고 조회합니다.
// 모든 조회에 회원 번호를 함께 사용하여 다른 회원의 장바구니에 접근하지 못하게 합니다.
public interface CartItemRepository extends JpaRepository<CartItem, Long> {

    // 회원의 장바구니를 조회합니다. join fetch는 상품을 한 번의 SQL로 함께 가져옵니다.
    @Query("""
            select c from CartItem c
            join fetch c.product
            where c.member.memberId = :memberId
            order by c.cartItemId
            """)
    List<CartItem> findCart(@Param("memberId") Long memberId);

    // 이미 담은 상품인지 찾습니다.
    Optional<CartItem> findByMemberMemberIdAndProductProductId(Long memberId, Long productId);

    // 회원이 담은 항목 1개를 찾습니다.
    Optional<CartItem> findByCartItemIdAndMemberMemberId(Long cartItemId, Long memberId);

    // 주문한 항목을 삭제하고 삭제한 개수를 돌려줍니다. (주문할 때 사용)
    @Modifying
    @Query("delete from CartItem c where c.cartItemId in :cartItemIds")
    int deleteItems(@Param("cartItemIds") List<Long> cartItemIds);
}
