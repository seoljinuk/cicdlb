package com.shopping.member;

// 회원의 권한입니다. members 테이블의 role 컬럼에 글자로 저장됩니다.
public enum Role {
    USER,   // 일반 회원
    ADMIN   // 관리자
}
