package com.moa.event.domain;

import com.moa.global.exception.ErrorCode;
import com.moa.global.exception.ErrorType;

public enum EventErrorCode implements ErrorCode {

    EVENT_NOT_FOUND(ErrorType.NOT_FOUND, "행사를 찾을 수 없습니다."),
    INVALID_EVENT_PERIOD(ErrorType.RULE_VIOLATION, "모집 시작, 모집 종료, 행사 일시의 순서를 확인해 주세요.");

    private final ErrorType type;
    private final String message;

    EventErrorCode(ErrorType type, String message) {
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
