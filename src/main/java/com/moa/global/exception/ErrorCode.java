package com.moa.global.exception;

/** 모듈별 오류 코드 enum이 구현한다. enum 상수 이름이 응답의 code가 된다. */
public interface ErrorCode {

    String name();

    ErrorType type();

    String message();
}
