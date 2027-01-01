package com.moa.global.exception;

/** enum 상수 이름이 응답의 code로 나가므로, 이름을 바꾸면 API도 바뀐다. */
public interface ErrorCode {

    String name();

    ErrorType type();

    String message();
}
