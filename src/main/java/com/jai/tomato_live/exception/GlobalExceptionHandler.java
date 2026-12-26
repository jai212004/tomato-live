package com.jai.tomato_live.exception;

import com.jai.tomato_live.dto.ErrorResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.NoSuchElementException;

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

        @ExceptionHandler(MethodArgumentNotValidException.class)
        public ResponseEntity<ErrorResponse> handleValidation(MethodArgumentNotValidException e) {
            FieldError first = e.getBindingResult().getFieldErrors().get(0);
            String message = first.getField() + " " + first.getDefaultMessage();
            ErrorResponse body = new ErrorResponse(400, "Bad Request", message);
            return ResponseEntity.status(400).body(body);
        }
        @ExceptionHandler(NoSuchElementException.class)
        public ResponseEntity<ErrorResponse> handleNotFound(NoSuchElementException e){
            ErrorResponse body = new ErrorResponse(404 , "Not Found" , e.getMessage());
            return ResponseEntity.status(404).body(body);
        }
        @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponse> handleaccessenied(AccessDeniedException e){
            ErrorResponse body = new ErrorResponse(403 , "access denied" , e.getMessage());
            return ResponseEntity.status(403).body(body);
        }
}
