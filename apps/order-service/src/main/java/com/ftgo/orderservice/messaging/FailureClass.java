package com.ftgo.orderservice.messaging;

import com.ftgo.orderservice.exception.ApplicationException;
import com.ftgo.orderservice.exception.InvalidInputException;
import com.ftgo.orderservice.exception.ResourceNotFoundException;
import com.ftgo.orderservice.exception.RuleViolationException;
import com.ftgo.orderservice.exception.ServiceUnavailableException;
import java.sql.SQLException;
import java.sql.SQLTransientConnectionException;
import java.util.List;
import java.util.Optional;
import org.jspecify.annotations.Nullable;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.QueryTimeoutException;
import org.springframework.dao.TransientDataAccessResourceException;
import org.springframework.transaction.CannotCreateTransactionException;

enum FailureClass {
  DEAD_LETTER,
  RETRY_FOREVER,
  LIMITED_RETRY;

  private static final int MAX_CAUSE_DEPTH = 16;
  private static final String QUERY_CANCELED = "57014";
  private static final List<String> UNAVAILABLE_SQL_STATE_PREFIXES = List.of("08", "53", "57P");

  static FailureClass of(Throwable exception) {
    @Nullable
    Throwable current = exception;
    for (int depth = 0; current != null && depth < MAX_CAUSE_DEPTH; depth++) {
      Optional<FailureClass> found = classify(current);
      if (found.isPresent()) {
        return found.get();
      }

      current = current.getCause();
    }

    return LIMITED_RETRY;
  }

  private static Optional<FailureClass> classify(Throwable exception) {
    if (
      exception instanceof InvalidInputException ||
      exception instanceof ResourceNotFoundException ||
      exception instanceof RuleViolationException
    ) {
      return Optional.of(DEAD_LETTER);
    }

    if (
      exception instanceof ConcurrencyFailureException || exception instanceof QueryTimeoutException
    ) {
      return Optional.of(LIMITED_RETRY);
    }

    if (
      exception instanceof ServiceUnavailableException ||
      exception instanceof DataAccessResourceFailureException ||
      exception instanceof TransientDataAccessResourceException ||
      exception instanceof CannotCreateTransactionException ||
      exception instanceof SQLTransientConnectionException ||
      (exception instanceof SQLException sqlException && isUnavailable(sqlException))
    ) {
      return Optional.of(RETRY_FOREVER);
    }

    if (exception instanceof ApplicationException) {
      return Optional.of(LIMITED_RETRY);
    }

    return Optional.empty();
  }

  private static boolean isUnavailable(SQLException exception) {
    String state = exception.getSQLState();

    return (
      state != null &&
      !state.equals(QUERY_CANCELED) &&
      UNAVAILABLE_SQL_STATE_PREFIXES.stream().anyMatch(state::startsWith)
    );
  }
}
