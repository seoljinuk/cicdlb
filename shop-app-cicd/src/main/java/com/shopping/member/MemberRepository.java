package com.shopping.member;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

// members 테이블에 데이터를 저장하고 조회합니다.
// 메소드의 이름을 규칙에 맞게 지으면 SQL을 자동으로 만들어 줍니다.
public interface MemberRepository extends JpaRepository<Member, Long> {

    // 이메일로 회원 1명을 찾습니다.
    Optional<Member> findByEmail(String email);

    // 같은 이메일이 이미 있는지 확인합니다.
    boolean existsByEmail(String email);
}
