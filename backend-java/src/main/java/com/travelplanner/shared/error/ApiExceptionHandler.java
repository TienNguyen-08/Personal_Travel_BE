package com.travelplanner.shared.error;

import com.travelplanner.shared.observability.RequestIdFilter;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.validation.method.ParameterValidationResult;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@RestControllerAdvice
public final class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(ApiExceptionHandler.class);
    private static final MediaType PROBLEM_JSON = MediaType.parseMediaType("application/problem+json");

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<Object> handleApiException(ApiException exception, HttpServletRequest request) {
        return response(exception.status(), exception.code(), exception.getMessage(), request, List.of());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Object> handleUnexpected(Exception exception, HttpServletRequest request) {
        LOG.error("Unhandled API exception type: {}", exception.getClass().getName());
        return response(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR", "Unexpected server error.",
                request, List.of());
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException exception,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        List<ValidationIssue> issues = new ArrayList<>();
        for (FieldError error : exception.getBindingResult().getFieldErrors()) {
            issues.add(new ValidationIssue(error.getField(), error.getDefaultMessage()));
        }
        exception.getBindingResult().getGlobalErrors().forEach(error ->
                issues.add(new ValidationIssue(error.getObjectName(), error.getDefaultMessage())));
        return response(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "Request validation failed.",
                servletRequest(request), sorted(issues));
    }

    @Override
    protected ResponseEntity<Object> handleHandlerMethodValidationException(
            HandlerMethodValidationException exception, HttpHeaders headers, HttpStatusCode status,
            WebRequest request) {
        if (status.is5xxServerError()) {
            return response(status, "INTERNAL_ERROR", "Unexpected server error.", servletRequest(request), List.of());
        }
        List<ValidationIssue> issues = new ArrayList<>();
        for (ParameterValidationResult result : exception.getParameterValidationResults()) {
            String name = result.getMethodParameter().getParameterName();
            String field = name == null ? "parameter" : name;
            result.getResolvableErrors().forEach(error ->
                    issues.add(new ValidationIssue(field, error.getDefaultMessage())));
        }
        return response(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "Request validation failed.",
                servletRequest(request), sorted(issues));
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception exception, Object body, HttpHeaders headers,
            HttpStatusCode status, WebRequest request) {
        String code;
        String detail;
        switch (status.value()) {
            case 400 -> {
                code = "BAD_REQUEST";
                detail = "Invalid request.";
            }
            case 404 -> {
                code = "NOT_FOUND";
                detail = "Resource not found.";
            }
            case 405 -> {
                code = "METHOD_NOT_ALLOWED";
                detail = "HTTP method is not supported for this resource.";
            }
            case 415 -> {
                code = "UNSUPPORTED_MEDIA_TYPE";
                detail = "Request media type is not supported.";
            }
            default -> {
                code = status.is5xxServerError() ? "INTERNAL_ERROR" : "HTTP_ERROR";
                detail = status.is5xxServerError() ? "Unexpected server error." : "Request could not be processed.";
            }
        }
        ResponseEntity<Object> result = response(status, code, detail, servletRequest(request), List.of());
        return new ResponseEntity<>(result.getBody(), mergeHeaders(headers), status);
    }

    private HttpHeaders mergeHeaders(HttpHeaders headers) {
        HttpHeaders result = new HttpHeaders();
        result.addAll(headers);
        result.setContentType(PROBLEM_JSON);
        return result;
    }

    private ResponseEntity<Object> response(HttpStatusCode status, String code, String detail,
            HttpServletRequest request, List<ValidationIssue> issues) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setTitle(HttpStatus.valueOf(status.value()).getReasonPhrase());
        problem.setInstance(java.net.URI.create(request.getRequestURI()));
        problem.setProperty("code", code);
        problem.setProperty("requestId", request.getAttribute(RequestIdFilter.ATTRIBUTE));
        if (!issues.isEmpty()) {
            problem.setProperty("violations", issues);
        }
        return ResponseEntity.status(status).contentType(PROBLEM_JSON).body(problem);
    }

    private HttpServletRequest servletRequest(WebRequest request) {
        return ((ServletWebRequest) request).getRequest();
    }

    private List<ValidationIssue> sorted(List<ValidationIssue> issues) {
        return issues.stream().sorted(Comparator.comparing(ValidationIssue::field)
                .thenComparing(ValidationIssue::message)).toList();
    }
}
