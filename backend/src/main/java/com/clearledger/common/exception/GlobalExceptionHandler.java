package com.clearledger.common.exception;

import com.clearledger.common.api.ApiError;
import com.clearledger.common.api.ErrorDetail;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(ValidationException.class)
    public ResponseEntity<ApiError> handleValidationException(ValidationException ex) {
        String reqId = UUID.randomUUID().toString();
        ApiError error = new ApiError("VALIDATION_ERROR", ex.getMessage(), ex.getDetails(), reqId);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> handleMethodArgumentNotValid(MethodArgumentNotValidException ex) {
        List<ErrorDetail> details = new ArrayList<>();
        for (FieldError fieldError : ex.getBindingResult().getFieldErrors()) {
            details.add(new ErrorDetail(fieldError.getField(), fieldError.getDefaultMessage()));
        }
        String reqId = UUID.randomUUID().toString();
        ApiError error = new ApiError("VALIDATION_ERROR", "Request validation failed", details, reqId);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ApiError> handleNotFound(ResourceNotFoundException ex) {
        String reqId = UUID.randomUUID().toString();
        ApiError error = new ApiError("NOT_FOUND", ex.getMessage(), null, reqId);
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
    }

    @ExceptionHandler(ConflictException.class)
    public ResponseEntity<ApiError> handleConflict(ConflictException ex) {
        String reqId = UUID.randomUUID().toString();
        ApiError error = new ApiError("CONFLICT", ex.getMessage(), null, reqId);
        return ResponseEntity.status(HttpStatus.CONFLICT).body(error);
    }

    @ExceptionHandler(InvalidStateTransitionException.class)
    public ResponseEntity<ApiError> handleInvalidStateTransition(InvalidStateTransitionException ex) {
        String reqId = UUID.randomUUID().toString();
        ApiError error = new ApiError("INVALID_TRANSITION", ex.getMessage(), null, reqId);
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY).body(error);
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ApiError> handleMaxUpload(MaxUploadSizeExceededException ex) {
        String reqId = UUID.randomUUID().toString();
        ApiError error = new ApiError("FILE_TOO_LARGE", "Uploaded file exceeds maximum allowed size.", null, reqId);
        return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE).body(error);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> handleGenericException(Exception ex) {
        String reqId = UUID.randomUUID().toString();
        log.error("Unhandled exception [reqId: {}]", reqId, ex);
        ApiError error = new ApiError("INTERNAL_ERROR", "An unexpected error occurred. Please contact support.", null, reqId);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
    }
}
