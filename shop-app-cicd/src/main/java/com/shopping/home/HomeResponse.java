package com.shopping.home;

import java.util.List;

// 홈페이지 데이터를 담는 클래스입니다.
// record로 만들면 생성자, getter가 자동으로 만들어지고, JSON으로 바뀌어 응답됩니다.
public record HomeResponse(String message, List<String> categories) {
}
