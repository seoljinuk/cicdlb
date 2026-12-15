package com.shopping.order;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

// 주문 요청입니다. 주문서 화면에서 입력한 배송 정보와 고객이 확인한 금액을 받습니다.
// 회원 번호와 주문할 상품은 받지 않습니다. 로그인 정보와 장바구니에서 꺼내어 사용합니다.
public record OrderRequest(

        @NotBlank(message = "받는 사람을 입력해 주세요.")
        @Size(max = 50, message = "받는 사람은 50자 이내로 입력해 주세요.")
        String receiverName,

        // 휴대 전화와 일반 전화(02-123-4567)를 모두 입력할 수 있습니다.
        // ^$| 는 빈 값일 때 @NotBlank의 문구만 보여 주기 위해서 붙입니다.
        @NotBlank(message = "전화번호를 입력해 주세요.")
        @Pattern(regexp = "^$|^0[0-9]{1,2}-[0-9]{3,4}-[0-9]{4}$", message = "전화번호는 010-1234-5678 형식으로 입력해 주세요.")
        String receiverPhone,

        @NotBlank(message = "우편번호를 입력해 주세요.")
        @Pattern(regexp = "^$|^[0-9]{5}$", message = "우편번호는 숫자 5자리로 입력해 주세요.")
        String zipcode,

        @NotBlank(message = "주소를 입력해 주세요.")
        @Size(max = 200, message = "주소는 200자 이내로 입력해 주세요.")
        String address,

        // 입력하지 않아도 됩니다.
        @Size(max = 99, message = "상세 주소는 99자 이내로 입력해 주세요.")
        String addressDetail,

        // 다음 주문에서 사용할 수 있도록 회원 정보에 주소를 저장할지 선택합니다.
        boolean saveAddress,

        // 고객이 화면에서 확인한 합계 금액입니다.
        Long expectedTotal) {

    // 주소와 상세 주소를 합친 값입니다. (최대 200자 + 공백 1자 + 99자 = 300자)
    public String fullAddress() {
        return (addressDetail == null || addressDetail.isBlank())
                ? address.trim() : address.trim() + " " + addressDetail.trim();
    }
}
