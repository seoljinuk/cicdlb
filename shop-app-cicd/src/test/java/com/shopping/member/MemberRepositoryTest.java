package com.shopping.member;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import jakarta.persistence.EntityManager;

// 회원을 저장하고 조회할 수 있는지 검사합니다.
// 테스트가 끝나면 저장한 데이터는 자동으로 취소(rollback)됩니다.
@SpringBootTest
@Transactional
class MemberRepositoryTest {

    private static final String EMAIL = "repository-test@example.com";

    @Autowired
    private MemberRepository memberRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void saveAndFind() {
        Member saved = memberRepository.save(
                Member.createUser(EMAIL, "암호화된값", "홍길동", "010-1234-5678"));

        // 메모리가 아니라 데이터베이스에서 다시 읽어 오도록 합니다.
        entityManager.flush();
        entityManager.clear();

        Member found = memberRepository.findByEmail(EMAIL).orElseThrow();
        assertThat(found.getMemberId()).isEqualTo(saved.getMemberId());
        assertThat(found.getName()).isEqualTo("홍길동");
        assertThat(found.getRole()).isEqualTo(Role.USER);
        assertThat(found.getCreatedAt()).isEqualTo(saved.getCreatedAt());
    }

    @Test
    void existsByEmail() {
        assertThat(memberRepository.existsByEmail(EMAIL)).isFalse();

        memberRepository.saveAndFlush(
                Member.createUser(EMAIL, "암호화된값", "홍길동", null));

        assertThat(memberRepository.existsByEmail(EMAIL)).isTrue();
    }
}
