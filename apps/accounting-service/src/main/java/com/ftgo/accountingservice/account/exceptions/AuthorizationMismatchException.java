package com.ftgo.accountingservice.account.exceptions;

import com.ftgo.platform.exception.RuleViolationException;
import java.util.UUID;

public class AuthorizationMismatchException extends RuleViolationException {

  public AuthorizationMismatchException(UUID orderId) {
    super(
      "authorization.mismatch",
      "Order " + orderId + " is already authorized for another amount."
    );
  }
}
