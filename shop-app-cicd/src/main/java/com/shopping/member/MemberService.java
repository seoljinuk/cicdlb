package com.shopping.member;

import java.util.Locale;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;

// 회원과 관련된 업무를 처리합니다.
@Service
@RequiredArgsConstructor
public class MemberService {

    private final MemberRepository memberRepository;
    private final PasswordEncoder passwordEncoder;

    // 회원 가입
    @Transactional
    public Long join(MemberJoinForm form) {
        String email = normalizeEmail(form.getEmail());

        if (memberRepository.existsByEmail(email)) {
            throw new DuplicateEmailException();
        }

        Member member = Member.createUser(
                email,
                passwordEncoder.encode(form.getPassword()),   // 비밀번호 암호화
                form.getName().trim(),
                emptyToNull(form.getPhone()));

        try {
            return memberRepository.saveAndFlush(member).getMemberId();
        } catch (DataIntegrityViolationException e) {
            // 두 사람이 동시에 같은 이메일로 가입한 경우입니다.
            throw new DuplicateEmailException();
        }
    }

    // 이메일의 앞뒤 공백을 없애고 소문자로 바꿉니다.
    static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private static String emptyToNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}
