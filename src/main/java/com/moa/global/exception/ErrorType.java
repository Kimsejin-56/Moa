package com.moa.global.exception;

public enum ErrorType {
    INVALID,
    NOT_FOUND,
    CONFLICT,

    /** 형식은 맞지만 업무 규칙에 어긋난다. */
    RULE_VIOLATION
}
