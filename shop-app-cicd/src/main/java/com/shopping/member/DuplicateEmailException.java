package com.shopping.member;

// 이미 가입된 이메일일 때 발생하는 예외입니다.
public class DuplicateEmailException extends RuntimeException {

    public DuplicateEmailException() {
        super("이미 사용 중인 이메일입니다.");
    }
}
