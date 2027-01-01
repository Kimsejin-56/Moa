package com.moa.identity.domain.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UserRegisterRequest(
        @NotNull
        @Pattern(regexp = "[a-z0-9]{4,20}", message = "영문 소문자와 숫자 4~20자로 입력해 주세요.")
        String loginId,

        // bcrypt는 72바이트까지만 처리하므로 한 글자가 1바이트인 문자만 받는다.
        @NotNull
        @Pattern(regexp = "[ -~]{8,64}", message = "영문, 숫자, 특수문자 8~64자로 입력해 주세요.")
        String password,

        @NotBlank @Size(max = 50) String displayName) {

    /** record 기본 구현은 비밀번호까지 출력하므로 로그에 남지 않게 제외한다. */
    @Override
    public String toString() {
        return "UserRegisterRequest[loginId=" + loginId + "]";
    }
}
