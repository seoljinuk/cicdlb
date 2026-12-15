package com.shopping.common;

import java.util.List;
import java.util.function.Function;

import org.springframework.data.domain.Page;

// 목록과 페이지 정보를 함께 담아 React로 보내는 응답입니다.
// page는 화면과 같이 1부터 시작합니다.
public record PageResponse<T>(
        List<T> content,       // 현재 페이지의 목록
        int page,              // 현재 페이지 번호 (1부터 시작)
        int totalPages,        // 전체 페이지 수
        long totalElements) {  // 전체 개수

    // Spring Data의 Page를 PageResponse로 바꿉니다. converter로 목록의 항목을 응답용 객체로 바꿉니다.
    public static <E, T> PageResponse<T> of(Page<E> page, Function<E, T> converter) {
        return new PageResponse<>(
                page.getContent().stream().map(converter).toList(),
                page.getNumber() + 1,
                page.getTotalPages(),
                page.getTotalElements());
    }
}
