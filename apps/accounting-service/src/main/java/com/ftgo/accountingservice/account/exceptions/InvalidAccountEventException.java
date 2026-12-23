package com.ftgo.accountingservice.account.exceptions;

import com.ftgo.platform.exception.FieldIssue;
import com.ftgo.platform.exception.InvalidInputException;
import java.util.List;

public class InvalidAccountEventException extends InvalidInputException {

  public InvalidAccountEventException(String message) {
    this(message, List.of());
  }

  public InvalidAccountEventException(String message, List<FieldIssue> issues) {
    super("account.invalid_event", message, issues);
  }
}
