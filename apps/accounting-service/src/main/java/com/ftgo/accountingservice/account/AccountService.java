package com.ftgo.accountingservice.account;

import com.ftgo.accountingservice.account.entities.Authorization;
import com.ftgo.accountingservice.account.eventstore.AccountEventStore;
import com.ftgo.accountingservice.account.exceptions.AccountNotFoundException;
import com.ftgo.platform.security.Caller;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
class AccountService {

  private final AccountEventStore accountEventStore;

  @Transactional(readOnly = true)
  public Authorization getAuthorization(UUID accountId, UUID orderId, Caller caller) {
    return accountEventStore
      .findAccount(accountId)
      .filter(account -> caller.isAdmin() || account.getId().equals(caller.accountId()))
      .orElseThrow(() -> new AccountNotFoundException(accountId))
      .authorizationFor(orderId);
  }
}
