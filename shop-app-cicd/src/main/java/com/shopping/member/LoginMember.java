package com.shopping.member;

import java.util.List;

import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;

import lombok.Getter;

// 로그인한 회원의 정보입니다. 로그인하는 동안 세션에 저장됩니다.
// 회원 번호와 이름을 사용하기 위하여 Spring Security의 User를 상속받습니다.
@Getter
public class LoginMember extends User {

    private final Long memberId;
    private final String name;
    private final Role role;

    public LoginMember(Member member) {
        super(member.getEmail(), member.getPassword(),
                List.of(new SimpleGrantedAuthority("ROLE_" + member.getRole().name())));
        this.memberId = member.getMemberId();
        this.name = member.getName();
        this.role = member.getRole();
    }
}
