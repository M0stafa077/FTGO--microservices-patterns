package com.ftgo.orderservice.exception;

import java.util.List;
import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public class InvalidInputException extends ApplicationException {

  private final List<FieldIssue> issues;

  public InvalidInputException(String code, String message, List<FieldIssue> issues) {
    super(code, message, null);
    this.issues = List.copyOf(issues);
  }

  @Override
  public HttpStatus status() {
    return HttpStatus.BAD_REQUEST;
  }
}
