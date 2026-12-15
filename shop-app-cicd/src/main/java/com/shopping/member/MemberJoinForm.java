package com.shopping.member;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

// 회원 가입 화면(React)에서 보낸 JSON 값을 담는 클래스입니다.
// role 필드는 만들지 않으므로, 요청에 role을 넣어도 항상 일반 회원(USER)으로 가입됩니다.
@Getter
@Setter
public class MemberJoinForm {

    @NotBlank(message = "이메일을 입력해 주세요.")
    @Email(message = "이메일 형식이 올바르지 않습니다.")
    @Size(max = 100, message = "이메일은 100자 이내로 입력해 주세요.")
    private String email;

    @NotBlank(message = "비밀번호를 입력해 주세요.")
    @Size(min = 8, max = 20, message = "비밀번호는 8자 이상 20자 이하로 입력해 주세요.")
    private String password;

    @NotBlank(message = "비밀번호를 한 번 더 입력해 주세요.")
    private String passwordConfirm;

    @NotBlank(message = "이름을 입력해 주세요.")
    @Size(max = 50, message = "이름은 50자 이내로 입력해 주세요.")
    private String name;

    // 입력하지 않아도 됩니다. 입력하면 형식을 검사합니다.
    @Pattern(regexp = "^$|^01[0-9]-[0-9]{3,4}-[0-9]{4}$", message = "전화번호는 010-1234-5678 형식으로 입력해 주세요.")
    private String phone;

    // 이메일의 앞뒤 공백을 없앤 다음에 형식을 검사하기 위하여 직접 작성합니다.
    public void setEmail(String email) {
        this.email = (email == null) ? null : email.trim();
    }
}
