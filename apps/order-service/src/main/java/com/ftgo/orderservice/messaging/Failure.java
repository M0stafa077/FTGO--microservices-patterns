package com.ftgo.orderservice.messaging;

import com.ftgo.orderservice.exception.ApplicationException;
import com.ftgo.orderservice.exception.InvalidInputException;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;
import org.springframework.kafka.listener.ErrorHandlingUtils;

record Failure(Exception exception, FailureClass failureClass) {
  private static final String UNKNOWN_CODE = "internal_error";
  private static final int DESCRIPTION_MAX_LENGTH = 1000;

  static Failure of(@Nullable Exception thrown) {
    Exception exception = ErrorHandlingUtils.findRootCause(thrown);
    if (exception == null) {
      exception = new IllegalStateException("The listener failed without an exception.");
    }
    return new Failure(exception, FailureClass.of(exception));
  }

  String code() {
    return exception instanceof ApplicationException application
      ? application.getCode()
      : UNKNOWN_CODE;
  }

  String description() {
    if (!(exception instanceof ApplicationException)) {
      return "The message handler failed with " + exception.getClass().getSimpleName() + ".";
    }

    Stream<String> issues =
      exception instanceof InvalidInputException invalid
        ? invalid
            .getIssues()
            .stream()
            .map(issue -> issue.pointer() + " " + issue.detail() + ".")
        : Stream.empty();

    String description = Stream.concat(
      Stream.of(String.valueOf(exception.getMessage())),
      issues
    ).collect(Collectors.joining(" "));
    return description.length() <= DESCRIPTION_MAX_LENGTH
      ? description
      : description.substring(0, DESCRIPTION_MAX_LENGTH);
  }

  int attempts(int maxAttempts) {
    return failureClass == FailureClass.DEAD_LETTER ? 1 : maxAttempts;
  }
}
