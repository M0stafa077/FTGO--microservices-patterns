package com.ftgo.accountingservice.account.eventstore;

import java.util.Arrays;
import java.util.Optional;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
enum AccountEventType {
  ACCOUNT_CREATED("AccountCreated"),
  ACCOUNT_AUTHORIZED("AccountAuthorized"),
  AUTHORIZATION_REVERSED("AuthorizationReversed"),
  AUTHORIZATION_REVISED("AuthorizationRevised");

  private final String storedName;

  static Optional<AccountEventType> of(String storedName) {
    return Arrays.stream(values())
      .filter(type -> type.storedName.equals(storedName))
      .findFirst();
  }
}
