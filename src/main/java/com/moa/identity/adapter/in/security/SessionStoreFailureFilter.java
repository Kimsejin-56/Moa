package com.moa.identity.adapter.in.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.annotation.Order;
import org.springframework.dao.DataAccessException;
import org.springframework.session.web.http.SessionRepositoryFilter;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.servlet.HandlerExceptionResolver;

/** 세션은 컨트롤러 밖의 필터에서 읽고 쓰므로, 그때 난 Redis 오류를 GlobalExceptionHandler로 넘긴다. */
@Component
@Order(SessionRepositoryFilter.DEFAULT_ORDER - 1)
class SessionStoreFailureFilter extends OncePerRequestFilter {

    private final HandlerExceptionResolver exceptionResolver;

    SessionStoreFailureFilter(@Qualifier("handlerExceptionResolver") HandlerExceptionResolver exceptionResolver) {
        this.exceptionResolver = exceptionResolver;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        try {
            chain.doFilter(request, response);
        } catch (DataAccessException ex) {
            if (response.isCommitted()) {
                throw ex;
            }
            exceptionResolver.resolveException(request, response, null, ex);
        }
    }
}
