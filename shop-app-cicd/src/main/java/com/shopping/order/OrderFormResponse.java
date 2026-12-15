package com.shopping.order;

import java.util.List;

import com.shopping.cart.Cart;
import com.shopping.cart.CartItemResponse;
import com.shopping.member.Member;

// 주문서 화면에 보여 줄 정보입니다. 회원 정보로 배송 정보를 미리 채웁니다.
public record OrderFormResponse(
        String receiverName,
        String receiverPhone,
        String zipcode,
        String address,
        String addressDetail,
        List<CartItemResponse> items,   // 주문할 수 있는 상품만
        long totalPrice,                // 주문 금액 (고객이 확인한 금액으로 다시 보냅니다.)
        int excludedCount) {            // 주문할 수 없어서 장바구니에 남는 상품의 종류 수

    public static OrderFormResponse of(Member member, Cart cart) {
        List<CartItemResponse> items = cart.getOrderableItems().stream().map(CartItemResponse::from).toList();
        return new OrderFormResponse(
                member.getName(),
                member.getPhone(),
                member.getZipcode(),
                member.getAddress(),
                member.getAddressDetail(),
                items,
                cart.getTotalPrice(),
                cart.getItems().size() - items.size());
    }
}
