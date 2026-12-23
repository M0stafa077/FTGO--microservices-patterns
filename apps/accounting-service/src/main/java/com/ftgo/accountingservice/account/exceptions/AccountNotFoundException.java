package com.ftgo.accountingservice.account.exceptions;

import com.ftgo.platform.exception.ResourceNotFoundException;
import java.util.UUID;

public class AccountNotFoundException extends ResourceNotFoundException {

  public AccountNotFoundException(UUID id) {
    super("account.not_found", "Account " + id + " does not exist.");
  }
}
