package com.shopping.common;

// 목록의 페이지 번호를 처리합니다.
public final class Paging {

    private static final int MAX_PAGE = 100_000;   // 너무 큰 번호로 생기는 오류를 막습니다.

    private Paging() {
    }

    // 화면의 페이지 번호(1부터 시작)를 Spring Data의 번호(0부터 시작)로 바꿉니다.
    public static int toIndex(int page) {
        return Math.clamp(page, 1, MAX_PAGE) - 1;
    }
}
