package com.ftgo.orderservice.exception;

import lombok.Getter;
import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpStatus;

@Getter
public abstract class ApplicationException extends RuntimeException {

  private final String code;

  protected ApplicationException(String code, String message, @Nullable Throwable cause) {
    super(message, cause);
    this.code = code;
  }

  public abstract HttpStatus status();
}
