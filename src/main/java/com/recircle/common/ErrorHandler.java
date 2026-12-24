package com.recircle.common;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/** Every error leaves the API as {@code { "code", "message" }}. */
@RestControllerAdvice
public class ErrorHandler extends ResponseEntityExceptionHandler {
    public record ErrorBody(String code, String message) {}

    @ExceptionHandler(ApiException.class)
    ResponseEntity<ErrorBody> handle(ApiException e) {
        return ResponseEntity.status(e.status()).body(new ErrorBody(e.code(), e.getMessage()));
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception e, Object body, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        String message = "The request is not valid.";
        if (e instanceof MethodArgumentNotValidException invalid && invalid.getFieldError() != null) {
            message = invalid.getFieldError().getField() + ": " + invalid.getFieldError().getDefaultMessage();
        }
        String code = status.value() == 404 ? "NOT_FOUND" : "INVALID_REQUEST";
        return ResponseEntity.status(status).headers(headers).body(new ErrorBody(code, message));
    }
}
