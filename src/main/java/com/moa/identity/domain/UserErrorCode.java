package com.moa.identity.domain;

import com.moa.global.exception.ErrorCode;
import com.moa.global.exception.ErrorType;

public enum UserErrorCode implements ErrorCode {

    USER_NOT_FOUND(ErrorType.NOT_FOUND, "회원을 찾을 수 없습니다."),
    LOGIN_ID_DUPLICATED(ErrorType.CONFLICT, "이미 사용 중인 아이디입니다.");

    private final ErrorType type;
    private final String message;

    UserErrorCode(ErrorType type, String message) {
        this.type = type;
        this.message = message;
    }

    @Override
    public ErrorType type() {
        return type;
    }

    @Override
    public String message() {
        return message;
    }
}
