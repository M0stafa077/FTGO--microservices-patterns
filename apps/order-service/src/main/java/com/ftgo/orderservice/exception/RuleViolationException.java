package com.ftgo.orderservice.exception;

import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpStatus;

public class RuleViolationException extends ApplicationException {

  public RuleViolationException(String code, String message) {
    this(code, message, null);
  }

  public RuleViolationException(String code, String message, @Nullable Throwable cause) {
    super(code, message, cause);
  }

  @Override
  public HttpStatus status() {
    return HttpStatus.UNPROCESSABLE_CONTENT;
  }
}
