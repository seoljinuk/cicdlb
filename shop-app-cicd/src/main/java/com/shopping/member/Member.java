package com.shopping.member;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

// members 테이블과 연결되는 클래스입니다. 객체 1개가 테이블의 1행이 됩니다.
@Entity
@Table(name = "members")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)  // JPA가 사용하는 기본 생성자
public class Member {

    // 번호는 데이터베이스가 자동으로 증가시켜 줍니다.
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long memberId;

    @Column(nullable = false, unique = true, length = 100)
    private String email;

    // BCrypt로 암호화한 값이 저장됩니다.
    @Column(nullable = false, length = 100)
    private String password;

    @Column(nullable = false, length = 50)
    private String name;

    @Column(length = 20)
    private String phone;

    @Column(length = 10)
    private String zipcode;

    @Column(length = 200)
    private String address;

    @Column(length = 100)
    private String addressDetail;

    // 숫자 대신 USER, ADMIN이라는 글자로 저장합니다.
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Role role;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    // 새로운 일반 회원을 만듭니다.
    public static Member createUser(String email, String encodedPassword, String name, String phone) {
        Member member = new Member();
        member.email = email;
        member.password = encodedPassword;
        member.name = name;
        member.phone = phone;
        member.role = Role.USER;
        member.createdAt = LocalDateTime.now().withNano(0);
        return member;
    }

    // 기본 배송 주소를 바꿉니다.
    public void changeAddress(String zipcode, String address, String addressDetail) {
        this.zipcode = zipcode;
        this.address = address;
        this.addressDetail = addressDetail;
    }
}
