package com.ftgo.platform.messaging;

import com.ftgo.platform.exception.FieldIssue;
import com.ftgo.platform.exception.InvalidInputException;
import java.util.List;
import org.jspecify.annotations.Nullable;

public class InvalidMessageException extends InvalidInputException {

  private static final String CODE = "message.invalid";

  public InvalidMessageException(String message) {
    this(message, List.of(), null);
  }

  public InvalidMessageException(String message, List<FieldIssue> issues) {
    this(message, issues, null);
  }

  public InvalidMessageException(String message, @Nullable Throwable cause) {
    this(message, List.of(), cause);
  }

  private InvalidMessageException(
    String message,
    List<FieldIssue> issues,
    @Nullable Throwable cause
  ) {
    super(CODE, message, issues, cause);
  }
}
