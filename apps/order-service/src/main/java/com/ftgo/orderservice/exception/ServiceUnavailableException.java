package com.ftgo.orderservice.exception;

import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpStatus;

public class ServiceUnavailableException extends ApplicationException {

  public ServiceUnavailableException(String code, String message) {
    this(code, message, null);
  }

  public ServiceUnavailableException(String code, String message, @Nullable Throwable cause) {
    super(code, message, cause);
  }

  @Override
  public HttpStatus status() {
    return HttpStatus.SERVICE_UNAVAILABLE;
  }
}
