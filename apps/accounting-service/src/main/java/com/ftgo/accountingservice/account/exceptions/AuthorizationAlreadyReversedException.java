package com.ftgo.accountingservice.account.exceptions;

import com.ftgo.platform.exception.RuleViolationException;
import java.util.UUID;

public class AuthorizationAlreadyReversedException extends RuleViolationException {

  public AuthorizationAlreadyReversedException(UUID orderId) {
    super(
      "authorization.reversed",
      "The authorization of order " + orderId + " is already reversed."
    );
  }
}
