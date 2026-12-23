package com.ftgo.accountingservice.account.exceptions;

import com.ftgo.platform.exception.ConflictException;
import java.util.UUID;

public class AccountChangedConcurrentlyException extends ConflictException {

  public AccountChangedConcurrentlyException(UUID id, Throwable cause) {
    super(
      "aggregate.concurrent_modification",
      "Account " + id + " was changed by another request. Reload it and try again.",
      cause
    );
  }
}
