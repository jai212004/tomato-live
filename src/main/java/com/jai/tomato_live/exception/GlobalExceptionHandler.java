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
        @ExceptionHandler(IllegalArgumentException.class)
        public ResponseEntity<ErrorResponse> handleBadInput(IllegalArgumentException e) {
            ErrorResponse body = new ErrorResponse(400, "Bad Request", e.getMessage());
            return ResponseEntity.status(400).body(body);
        }

        @ExceptionHandler(IllegalStateException.class)
        public ResponseEntity<ErrorResponse> handleConflict(IllegalStateException e) {
            ErrorResponse body = new ErrorResponse(409, "Conflict", e.getMessage());
            return ResponseEntity.status(409).body(body);
        }
}
