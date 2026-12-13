package com.cooperative.olive.exception;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void accessDenied_returns403_notAn500() {
        var response = handler.handleAccessDenied(new AccessDeniedException("refusé"));
        assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
        assertFalse(response.getBody().success());
    }

    @Test
    void businessException_returns400() {
        var response = handler.handleBusiness(new BusinessException("règle métier"));
        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("règle métier", response.getBody().message());
    }

    @Test
    void notFound_returns404() {
        var response = handler.handleNotFound(new ResourceNotFoundException("absent"));
        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
    }

    @Test
    void unexpectedError_returns500_withoutLeakingDetails() {
        var response = handler.handleUnhandled(new IllegalStateException("secret interne"));
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        assertFalse(response.getBody().message().contains("secret interne"));
    }
}
