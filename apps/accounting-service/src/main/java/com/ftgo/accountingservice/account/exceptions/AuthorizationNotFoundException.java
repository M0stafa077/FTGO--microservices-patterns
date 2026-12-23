package com.ftgo.accountingservice.account.exceptions;

import com.ftgo.platform.exception.ResourceNotFoundException;
import java.util.UUID;

public class AuthorizationNotFoundException extends ResourceNotFoundException {

  public AuthorizationNotFoundException(UUID orderId) {
    super("authorization.not_found", "Order " + orderId + " has no authorization.");
  }
}
