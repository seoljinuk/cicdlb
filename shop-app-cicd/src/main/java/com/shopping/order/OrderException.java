package com.shopping.order;

// 주문이나 배송을 처리할 수 없을 때 발생하는 예외입니다.
// 예외의 메시지를 JSON으로 보내고, React가 화면에 그대로 보여 줍니다.
public class OrderException extends RuntimeException {

    public OrderException(String message) {
        super(message);
    }
}
