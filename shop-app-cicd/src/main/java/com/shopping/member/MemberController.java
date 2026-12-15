package com.shopping.member;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

// 회원 가입과 로그인한 회원 정보를 JSON으로 주고받습니다.
// 로그인(POST /api/members/login)과 로그아웃(POST /api/members/logout)은 Spring Security가 처리합니다.
@RestController
@RequestMapping("/api/members")
@RequiredArgsConstructor
public class MemberController {

    private final MemberService memberService;

    // 회원 가입 : 201(성공), 400(입력 값 오류), 409(이메일 중복)
    @PostMapping("/join")
    public ResponseEntity<Map<String, String>> join(@Valid @RequestBody MemberJoinForm form,
                                                    BindingResult result) {
        // 비밀번호와 비밀번호 확인이 같은지 검사합니다.
        if (form.getPassword() != null && !form.getPassword().equals(form.getPasswordConfirm())) {
            result.rejectValue("passwordConfirm", "different", "비밀번호가 서로 다릅니다.");
        }

        // 입력 값이 잘못되었으면 항목별 오류 문구를 보냅니다.
        if (result.hasErrors()) {
            return ResponseEntity.badRequest().body(toErrors(result));
        }

        try {
            memberService.join(form);
        } catch (DuplicateEmailException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("email", e.getMessage()));
        }
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    // 로그인한 회원 정보 : 200(로그인함), 401(로그인하지 않음)
    @GetMapping("/me")
    public ResponseEntity<MemberResponse> me(@AuthenticationPrincipal LoginMember loginMember) {
        if (loginMember == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        return ResponseEntity.ok(MemberResponse.from(loginMember));
    }

    // 항목 이름과 오류 문구를 담습니다. 한 항목에 오류가 여러 개이면 첫 번째 문구만 담습니다.
    private static Map<String, String> toErrors(BindingResult result) {
        Map<String, String> errors = new LinkedHashMap<>();
        for (FieldError error : result.getFieldErrors()) {
            errors.putIfAbsent(error.getField(), error.getDefaultMessage());
        }
        return errors;
    }
}
