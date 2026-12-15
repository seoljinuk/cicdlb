// shop-app/src/main/java/com/shopping/cart/CartItem.java
package com.shopping.cart;

import java.time.LocalDateTime;

import com.shopping.member.Member;
import com.shopping.product.Product;
import com.shopping.product.ProductStatus;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

// cart_items 테이블과 연결되는 클래스입니다. 장바구니에 담은 상품 1개가 1행이 됩니다.
@Entity
@Table(name = "cart_items")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class CartItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long cartItemId;

    // 장바구니의 주인입니다. 회원 1명이 여러 개를 담을 수 있습니다. (N : 1)
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "member_id")
    private Member member;

    // 담은 상품입니다. 상품 1개가 여러 회원의 장바구니에 담길 수 있습니다. (N : 1)
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id")
    private Product product;

    @Column(nullable = false)
    private int quantity;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    // 장바구니에 담을 상품을 만듭니다.
    public static CartItem create(Member member, Product product, int quantity) {
        CartItem item = new CartItem();
        item.member = member;
        item.product = product;
        item.quantity = quantity;
        item.createdAt = LocalDateTime.now().withNano(0);
        return item;
    }

    // 수량을 바꿉니다. @Transactional 안에서 호출하면 자동으로 UPDATE됩니다.
    public void changeQuantity(int quantity) {
        this.quantity = quantity;
    }

    // 상품의 현재 가격으로 금액을 계산합니다. 금액이 클 수 있으므로 long을 사용합니다.
    public long getTotalPrice() {
        return (long) product.getPrice() * quantity;
    }

    // 판매 중인 상품인지 확인합니다.
    public boolean isOnSale() {
        return product.getStatus() == ProductStatus.SALE;
    }

    // 주문할 수 없는 이유를 알려 줍니다. 문제가 없으면 null입니다.
    // 담은 다음에 재고나 판매 상태가 바뀔 수 있으므로 조회할 때마다 검사합니다.
    public String getProblem() {
        if (!isOnSale()) {
            return "판매가 중지된 상품입니다.";
        }
        if (product.isSoldOut()) {
            return "품절된 상품입니다.";
        }
        if (quantity > product.getStock()) {
            return "재고가 " + product.getStock() + "개 남았습니다. 수량을 줄여 주세요.";
        }
        return null;
    }

    public boolean isOrderable() {
        return getProblem() == null;
    }
}