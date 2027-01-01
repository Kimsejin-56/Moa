package com.moa.global.exception;

import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.QueryTimeoutException;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.RedisSystemException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    @ExceptionHandler
    ProblemDetail handleBusiness(BusinessException ex) {
        var status = switch (ex.getErrorCode().type()) {
            case INVALID -> HttpStatus.BAD_REQUEST;
            case NOT_FOUND -> HttpStatus.NOT_FOUND;
            case CONFLICT -> HttpStatus.CONFLICT;
            case RULE_VIOLATION -> HttpStatus.UNPROCESSABLE_CONTENT;
        };
        return problem(status, ex.getErrorCode().name(), ex.getMessage());
    }

    @ExceptionHandler
    ProblemDetail handleAuthentication(AuthenticationException ex) {
        return problem(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "로그인이 필요합니다.");
    }

    @ExceptionHandler
    ProblemDetail handleLoginFailure(BadCredentialsException ex) {
        return problem(HttpStatus.UNAUTHORIZED, "LOGIN_FAILED", "아이디 또는 비밀번호가 올바르지 않습니다.");
    }

    /** 로그인 중 DB 장애도 AuthenticationException이므로, 비밀번호가 틀린 것처럼 401로 응답하지 않게 구분한다. */
    @ExceptionHandler
    ProblemDetail handleAuthenticationSystemFailure(AuthenticationServiceException ex) {
        return handleUnexpected(ex);
    }

    @ExceptionHandler
    ProblemDetail handleAccessDenied(AccessDeniedException ex) {
        return problem(HttpStatus.FORBIDDEN, "FORBIDDEN", "요청을 허용할 수 없습니다.");
    }

    @ExceptionHandler({RedisConnectionFailureException.class, RedisSystemException.class, QueryTimeoutException.class})
    ProblemDetail handleUnavailable(Exception ex) {
        // 장애 중에는 모든 요청이 여기로 오므로 스택 트레이스까지 남기지 않는다.
        log.error("저장소가 응답하지 않음: {}", ex.toString());
        return problem(HttpStatus.SERVICE_UNAVAILABLE, "SERVICE_UNAVAILABLE", "잠시 후 다시 시도해 주세요.");
    }

    @ExceptionHandler
    ProblemDetail handleUnexpected(Exception ex) {
        log.error("예상하지 못한 오류", ex);
        return problem(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR", "서버에서 오류가 발생했습니다.");
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception ex, Object body, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        if (status.is5xxServerError()) {
            return ResponseEntity.internalServerError().body(handleUnexpected(ex));
        }
        var code = status.value() == 400 ? "INVALID_REQUEST" : HttpStatus.valueOf(status.value()).name();
        return super.handleExceptionInternal(ex, problem(status, code, describe(ex)), headers, status, request);
    }

    private static String describe(Exception ex) {
        if (ex instanceof MethodArgumentNotValidException invalid) {
            return invalid.getFieldErrors().stream()
                    .map(error -> error.getField() + ": " + error.getDefaultMessage())
                    .sorted()
                    .collect(Collectors.joining(", "));
        }
        return "요청을 처리할 수 없습니다.";
    }

    private static ProblemDetail problem(HttpStatusCode status, String code, String detail) {
        var problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setProperty("code", code);
        return problem;
    }
}
