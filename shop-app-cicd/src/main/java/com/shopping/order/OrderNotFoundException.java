package com.shopping.order;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

// 주문이 없거나 다른 회원의 주문일 때 발생하는 예외입니다. 404로 응답합니다.
@ResponseStatus(HttpStatus.NOT_FOUND)
public class OrderNotFoundException extends RuntimeException {

    public OrderNotFoundException() {
        super("주문을 찾을 수 없습니다.");
    }
}
