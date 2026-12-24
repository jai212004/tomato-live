package com.jai.tomato_live.exception;

import com.jai.tomato_live.dto.ErrorResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

    @RestControllerAdvice
    public class GlobalExceptionHandler {

        @ExceptionHandler(BadCredentialsException.class)
        public ResponseEntity<ErrorResponse> handleBadCredentials(BadCredentialsException e) {
            ErrorResponse body = new ErrorResponse(401, "Unauthorized", e.getMessage());
            return ResponseEntity.status(401).body(body);
        }
}
