package com.shopping.order;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

// 관리자가 발송할 때 입력하는 값입니다. 예 : {"courier": "연습택배", "trackingNo": "1234567890"}
public record ShipRequest(

        @NotBlank(message = "택배사를 입력해 주세요.")
        @Size(max = 50, message = "택배사는 50자 이내로 입력해 주세요.")
        String courier,

        @NotNull(message = "운송장 번호를 입력해 주세요.")
        @Pattern(regexp = "^[0-9]{10,14}$", message = "운송장 번호는 숫자 10자리 이상 14자리 이하로 입력해 주세요.")
        String trackingNo) {
}
