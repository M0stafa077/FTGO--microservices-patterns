package com.ftgo.orderservice.exception;

import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.Nullable;
import org.springframework.beans.TypeMismatchException;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.TransientDataAccessException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.transaction.CannotCreateTransactionException;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@Slf4j
@RestControllerAdvice
@RequiredArgsConstructor
class ApiExceptionHandler extends ResponseEntityExceptionHandler {

  static final String DEPENDENCY_UNAVAILABLE =
    "A dependency is temporarily unavailable. Retry later.";
  private static final String UNEXPECTED_ERROR = "An unexpected error occurred.";
  private static final String INVALID_REQUEST = "The request is not valid.";
  private static final String INVALID_JSON = "The request body is not valid JSON.";
  private static final String REQUEST_INVALID = "request.invalid";
  private static final String WHOLE_VALUE = "#";

  private final ProblemDetailsWriter writer;

  @ExceptionHandler(ApplicationException.class)
  ResponseEntity<Object> handleApplicationException(
    ApplicationException exception,
    HttpServletRequest request
  ) {
    HttpStatus status = exception.status();
    if (status.is5xxServerError()) {
      log.error("Request failed with {}", exception.getCode(), exception);
      return problem(request, status, exception.getCode(), DEPENDENCY_UNAVAILABLE, List.of());
    }
    List<FieldIssue> issues =
      exception instanceof InvalidInputException invalid ? invalid.getIssues() : List.of();
    return problem(request, status, exception.getCode(), exception.getMessage(), issues);
  }

  @ExceptionHandler({
    DataAccessResourceFailureException.class,
    TransientDataAccessException.class,
    CannotCreateTransactionException.class,
  })
  ResponseEntity<Object> handleDatabaseUnavailable(
    Exception exception,
    HttpServletRequest request
  ) {
    log.error("Request failed with database.unavailable", exception);
    return problem(
      request,
      HttpStatus.SERVICE_UNAVAILABLE,
      "database.unavailable",
      DEPENDENCY_UNAVAILABLE,
      List.of()
    );
  }

  @ExceptionHandler(Exception.class)
  ResponseEntity<Object> handleUnexpected(Exception exception, HttpServletRequest request) {
    log.error("Request failed with internal_error", exception);
    return problem(
      request,
      HttpStatus.INTERNAL_SERVER_ERROR,
      "internal_error",
      UNEXPECTED_ERROR,
      List.of()
    );
  }

  @Override
  protected @Nullable ResponseEntity<Object> handleMethodArgumentNotValid(
    MethodArgumentNotValidException exception,
    HttpHeaders headers,
    HttpStatusCode status,
    WebRequest request
  ) {
    List<FieldIssue> issues = exception
      .getBindingResult()
      .getAllErrors()
      .stream()
      .map(this::issueOf)
      .toList();
    return invalidRequest(request, issues);
  }

  @Override
  protected @Nullable ResponseEntity<Object> handleHandlerMethodValidationException(
    HandlerMethodValidationException exception,
    HttpHeaders headers,
    HttpStatusCode status,
    WebRequest request
  ) {
    List<FieldIssue> issues = exception
      .getAllErrors()
      .stream()
      .map(error -> new FieldIssue(WHOLE_VALUE, messageOf(error)))
      .toList();
    return invalidRequest(request, issues);
  }

  @Override
  protected @Nullable ResponseEntity<Object> handleTypeMismatch(
    TypeMismatchException exception,
    HttpHeaders headers,
    HttpStatusCode status,
    WebRequest request
  ) {
    String detail = UUID.class.equals(exception.getRequiredType())
      ? "must match format \"uuid\""
      : "has an invalid type";
    return invalidRequest(request, List.of(new FieldIssue(WHOLE_VALUE, detail)));
  }

  @Override
  protected @Nullable ResponseEntity<Object> handleHttpMessageNotReadable(
    HttpMessageNotReadableException exception,
    HttpHeaders headers,
    HttpStatusCode status,
    WebRequest request
  ) {
    return problem(servletRequestOf(request), status, "http.400", INVALID_JSON, List.of());
  }

  @Override
  protected @Nullable ResponseEntity<Object> handleExceptionInternal(
    Exception exception,
    @Nullable Object body,
    HttpHeaders headers,
    HttpStatusCode status,
    WebRequest request
  ) {
    String detail = status.is5xxServerError() ? DEPENDENCY_UNAVAILABLE : exception.getMessage();
    return ResponseEntity.status(status)
      .headers(headers)
      .contentType(MediaType.APPLICATION_PROBLEM_JSON)
      .body(problemOf(servletRequestOf(request), status, "http." + status.value(), detail));
  }

  private ResponseEntity<Object> invalidRequest(WebRequest request, List<FieldIssue> issues) {
    return problem(
      servletRequestOf(request),
      HttpStatus.BAD_REQUEST,
      REQUEST_INVALID,
      INVALID_REQUEST,
      issues
    );
  }

  private ResponseEntity<Object> problem(
    HttpServletRequest request,
    HttpStatusCode status,
    String code,
    @Nullable String detail,
    List<FieldIssue> issues
  ) {
    String safeDetail = detail == null ? UNEXPECTED_ERROR : detail;
    return writer.response(writer.problem(request, status, code, safeDetail, issues));
  }

  private ProblemDetail problemOf(
    HttpServletRequest request,
    HttpStatusCode status,
    String code,
    @Nullable String detail
  ) {
    String safeDetail = detail == null ? UNEXPECTED_ERROR : detail;
    return writer.problem(request, status, code, safeDetail, List.of());
  }

  private FieldIssue issueOf(ObjectError error) {
    if (error instanceof FieldError fieldError) {
      return new FieldIssue(pointerOf(fieldError.getField()), messageOf(error));
    }
    return new FieldIssue(WHOLE_VALUE, messageOf(error));
  }

  private static String pointerOf(String field) {
    return "#/" + field.replace("[", ".").replace("]", "").replace('.', '/');
  }

  private static String messageOf(MessageSourceResolvable error) {
    String message = error.getDefaultMessage();
    return message == null ? "is not valid" : message;
  }

  private static HttpServletRequest servletRequestOf(WebRequest request) {
    HttpServletRequest servletRequest = ((NativeWebRequest) request).getNativeRequest(
      HttpServletRequest.class
    );
    if (servletRequest == null) {
      throw new IllegalStateException("The request is not an HTTP servlet request");
    }
    return servletRequest;
  }
}
