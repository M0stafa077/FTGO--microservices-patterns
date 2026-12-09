package com.ftgo.orderservice.exception;

import java.util.List;
import lombok.Getter;
import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpStatus;

@Getter
public class InvalidInputException extends ApplicationException {

  private final List<FieldIssue> issues;

  public InvalidInputException(String code, String message, List<FieldIssue> issues) {
    this(code, message, issues, null);
  }

  public InvalidInputException(
    String code,
    String message,
    List<FieldIssue> issues,
    @Nullable Throwable cause
  ) {
    super(code, message, cause);
    this.issues = List.copyOf(issues);
  }

  @Override
  public HttpStatus status() {
    return HttpStatus.BAD_REQUEST;
  }
}
