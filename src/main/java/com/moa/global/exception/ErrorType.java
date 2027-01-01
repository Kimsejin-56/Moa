package com.moa.global.exception;

/** 오류의 종류. HTTP 상태로 바꾸는 일은 GlobalExceptionHandler가 맡는다. */
public enum ErrorType {
    INVALID,
    NOT_FOUND,
    CONFLICT,
    /** 형식은 맞지만 업무 규칙에 어긋난다. */
    RULE_VIOLATION
}
