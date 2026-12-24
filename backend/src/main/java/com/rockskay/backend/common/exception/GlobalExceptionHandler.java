package com.rockskay.backend.common.exception;

import com.rockskay.backend.auth.exception.ForbiddenException;
import com.rockskay.backend.auth.exception.InvalidTokenException;
import com.rockskay.backend.auth.exception.TokenExpiredException;
import com.rockskay.backend.auth.exception.UnauthorizedException;
import com.rockskay.backend.common.dto.ErrorResponse;
import com.rockskay.backend.common.exception.resource.DuplicateResourceException;
import com.rockskay.backend.common.exception.resource.ResourceAlreadyVerifiedException;
import com.rockskay.backend.common.exception.resource.ResourceNotFoundException;
import com.rockskay.backend.common.exception.resource.ResourceNotVerifiedException;
import com.rockskay.backend.otp.exception.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.List;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

        @ExceptionHandler({
                        DuplicateResourceException.class,
                        ResourceAlreadyVerifiedException.class
        })
        public ResponseEntity<ErrorResponse> handleConflict(RuntimeException ex) {
                return ResponseEntity.status(HttpStatus.CONFLICT)
                                .body(ErrorResponse.of(HttpStatus.CONFLICT.value(), ex.getMessage()));
        }

        @ExceptionHandler(ResourceNotFoundException.class)
        public ResponseEntity<ErrorResponse> handleNotFound(ResourceNotFoundException ex) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                                .body(ErrorResponse.of(HttpStatus.NOT_FOUND.value(), ex.getMessage()));
        }

        @ExceptionHandler(MethodArgumentNotValidException.class)
        public ResponseEntity<ErrorResponse> handleValidation(MethodArgumentNotValidException ex) {
                List<String> errors = ex.getBindingResult()
                                .getFieldErrors()
                                .stream()
                                .map(this::formatFieldError)
                                .toList();

                String summary = errors.size() == 1
                                ? errors.get(0)
                                : "Please check the highlighted fields and try again.";

                return ResponseEntity.badRequest()
                                .body(ErrorResponse.of(HttpStatus.BAD_REQUEST.value(), summary, errors));
        }

        @ExceptionHandler({
                        UnauthorizedException.class,
                        InvalidTokenException.class,
                        TokenExpiredException.class,
                        AuthenticationException.class
        })
        public ResponseEntity<ErrorResponse> handleUnauthorized(Exception ex) {
                String message = switch (ex) {
                        case BadCredentialsException ignored -> "Invalid email or password.";
                        case LockedException ignored ->
                                "Your account is temporarily locked due to multiple failed login attempts. Please try again later.";
                        case DisabledException ignored ->
                                "Your account is not active. Please verify your email or contact support.";
                        default -> (ex.getMessage() != null && !ex.getMessage().isBlank())
                                        ? ex.getMessage()
                                        : "Authentication failed. Please sign in again.";
                };

                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                                .body(ErrorResponse.of(HttpStatus.UNAUTHORIZED.value(), message));
        }

        @ExceptionHandler({
                        ForbiddenException.class,
                        ResourceNotVerifiedException.class,
                        AccessDeniedException.class
        })
        public ResponseEntity<ErrorResponse> handleForbidden(Exception ex) {
                String message = ex instanceof AccessDeniedException
                                ? "You do not have permission to perform this action."
                                : ex.getMessage();

                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                                .body(ErrorResponse.of(HttpStatus.FORBIDDEN.value(), message));
        }

        @ExceptionHandler({
                        OtpAttemptsExceededException.class,
                        OtpCooldownException.class,
                        OtpRateLimitExceededException.class
        })
        public ResponseEntity<ErrorResponse> handleTooManyRequests(RuntimeException ex) {
                return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                                .body(ErrorResponse.of(HttpStatus.TOO_MANY_REQUESTS.value(), ex.getMessage()));
        }

        @ExceptionHandler({
                        InvalidOtpException.class,
                        OtpExpiredException.class,
                        OtpNotFoundException.class,
                        IllegalArgumentException.class,
                        MissingServletRequestParameterException.class,
                        MissingServletRequestPartException.class,
                        MultipartException.class
        })
        public ResponseEntity<ErrorResponse> handleBadRequest(Exception ex) {
                return ResponseEntity.badRequest()
                                .body(ErrorResponse.of(HttpStatus.BAD_REQUEST.value(), ex.getMessage()));
        }

        @ExceptionHandler(HttpMessageNotReadableException.class)
        public ResponseEntity<ErrorResponse> handleUnreadableBody(HttpMessageNotReadableException ignored) {
                return ResponseEntity.badRequest()
                                .body(ErrorResponse.of(
                                                HttpStatus.BAD_REQUEST.value(),
                                                "Invalid request format. Please check your input values and try again."));
        }

        @ExceptionHandler(MaxUploadSizeExceededException.class)
        public ResponseEntity<ErrorResponse> handleMaxUploadSize(MaxUploadSizeExceededException ignored) {
                return ResponseEntity.status(HttpStatus.valueOf(413))
                                .body(ErrorResponse.of(
                                                413,
                                                "Uploaded file is too large. Maximum allowed size is 5 MB."));
        }

        @ExceptionHandler(NoResourceFoundException.class)
        public ResponseEntity<ErrorResponse> handleNoResource(NoResourceFoundException ex) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                                .body(ErrorResponse.of(
                                                HttpStatus.NOT_FOUND.value(),
                                                "The requested endpoint was not found. Make sure the backend is up to date."));
        }

        @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
        public ResponseEntity<ErrorResponse> handleMethodNotAllowed(HttpRequestMethodNotSupportedException ex) {
                return ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED)
                                .body(ErrorResponse.of(
                                                HttpStatus.METHOD_NOT_ALLOWED.value(),
                                                "This HTTP method is not supported for this endpoint."));
        }

        @ExceptionHandler(Exception.class)
        public ResponseEntity<ErrorResponse> handleException(Exception ex) {
                log.error("Unhandled exception occurred", ex);
                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                                .body(ErrorResponse.of(
                                                HttpStatus.INTERNAL_SERVER_ERROR.value(),
                                                "Something went wrong on our end. Please try again in a moment."));
        }

        private String formatFieldError(FieldError error) {
                String defaultMsg = error.getDefaultMessage();
                if (defaultMsg == null || defaultMsg.isBlank()) {
                        return humanizeFieldName(error.getField()) + " is invalid.";
                }
                if (defaultMsg.startsWith("must ")) {
                        return humanizeFieldName(error.getField()) + " " + defaultMsg + ".";
                }
                return defaultMsg;
        }

        private String humanizeFieldName(String field) {
                if (field == null || field.isBlank())
                        return "Field";
                String spaced = field.replaceAll("([a-z])([A-Z])", "$1 $2").toLowerCase();
                return Character.toUpperCase(spaced.charAt(0)) + spaced.substring(1);
        }
}
