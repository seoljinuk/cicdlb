package com.shopping.member;

// React로 보내는 회원 정보입니다. 비밀번호는 넣지 않습니다.
public record MemberResponse(Long memberId, String email, String name, String role) {

    public static MemberResponse from(LoginMember loginMember) {
        return new MemberResponse(
                loginMember.getMemberId(),
                loginMember.getUsername(),      // 로그인할 때 사용한 이메일
                loginMember.getName(),
                loginMember.getRole().name());
    }
}
