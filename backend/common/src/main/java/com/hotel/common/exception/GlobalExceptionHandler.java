package com.hotel.common.exception;

import com.hotel.common.enums.ValidationMessage;
import com.hotel.common.ApiError;
import com.hotel.common.enums.ErrorMessage;
import jakarta.validation.ConstraintViolationException;
import java.util.List;
import org.slf4j.LoggerFactory;
import org.springframework.web.ErrorResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.ServletRequestBindingException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

@RestControllerAdvice
public class GlobalExceptionHandler {
    record FieldIssue(String field, String message) {}

    @ExceptionHandler(ApiError.class)
    ResponseEntity<?> business(ApiError error) {
        return ResponseEntity.status(error.status()).body(error.body());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<?> invalidDto(MethodArgumentNotValidException error) {
        return invalid(error.getBindingResult().getFieldErrors().stream()
            .map(field -> new FieldIssue(field.getField(), ValidationMessage.forConstraint(field.getCode()).getText())).toList());
    }

    @ExceptionHandler(ConstraintViolationException.class)
    ResponseEntity<?> invalidParameters(ConstraintViolationException error) {
        return invalid(error.getConstraintViolations().stream()
            .map(field -> new FieldIssue(field.getPropertyPath().toString(), ValidationMessage.forConstraint(
                field.getConstraintDescriptor().getAnnotation().annotationType().getSimpleName()).getText())).toList());
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, ServletRequestBindingException.class,
        MethodArgumentTypeMismatchException.class})
    ResponseEntity<?> malformed() {
        return invalid(List.of());
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    ResponseEntity<?> tooLarge() {
        return ResponseEntity.status(413).body(ApiError.body(ErrorMessage.FILE_TOO_LARGE, List.of()));
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<?> unexpected(Exception error) {
        if (error instanceof ErrorResponse response && response.getStatusCode().is4xxClientError()) {
            return new ResponseEntity<>(ApiError.body(ErrorMessage.INVALID_REQUEST, List.of()),
                response.getHeaders(), response.getStatusCode());
        }
        LoggerFactory.getLogger(getClass()).error("Unexpected request failure: {}", error.getClass().getName());
        return ResponseEntity.internalServerError().body(ApiError.body(ErrorMessage.INTERNAL_ERROR, List.of()));
    }

    private ResponseEntity<?> invalid(List<FieldIssue> details) {
        return ResponseEntity.badRequest().body(ApiError.body(ErrorMessage.CHECK_FORM_INPUT, details));
    }
}
