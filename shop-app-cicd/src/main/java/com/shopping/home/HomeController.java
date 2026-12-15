package com.shopping.home;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

// 첫 화면(홈페이지)에 보여 줄 데이터를 JSON으로 응답하는 컨트롤러입니다.
// 화면은 React가 만들고, 이 컨트롤러는 데이터만 보내 줍니다.
@RestController
public class HomeController {

    // 홈페이지에 보여 줄 상품 카테고리 목록입니다.
    private static final List<String> CATEGORIES = List.of("가전", "캠핑", "의류", "식품", "도서");

    // http://localhost:9000/api/home 요청을 처리합니다.
    @GetMapping("/api/home")
    public HomeResponse home() {
        return new HomeResponse("쇼핑몰에 오신 것을 환영합니다.", CATEGORIES);
    }
}
