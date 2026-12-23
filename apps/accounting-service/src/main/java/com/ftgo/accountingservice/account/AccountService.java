package com.ftgo.accountingservice.account;

import com.ftgo.accountingservice.account.entities.Account;
import com.ftgo.accountingservice.account.entities.Authorization;
import com.ftgo.accountingservice.account.eventstore.AccountEventStore;
import com.ftgo.accountingservice.account.exceptions.AccountNotFoundException;
import com.ftgo.accountingservice.money.Money;
import com.ftgo.platform.security.Caller;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
class AccountService {

  private final AccountEventStore accountEventStore;
  private final Clock clock;

  @Transactional(readOnly = true)
  public Authorization getAuthorization(UUID accountId, UUID orderId, Caller caller) {
    return accountEventStore
      .findAccount(accountId)
      .filter(account -> caller.isAdmin() || account.getId().equals(caller.accountId()))
      .orElseThrow(() -> new AccountNotFoundException(accountId))
      .authorizationFor(orderId);
  }

  @Transactional(propagation = Propagation.MANDATORY)
  public void openAccount(UUID accountId) {
    if (accountEventStore.findAccount(accountId).isPresent()) {
      return;
    }
    accountEventStore.append(Account.open(accountId, now()));
  }

  @Transactional(propagation = Propagation.MANDATORY)
  public void authorize(UUID accountId, UUID orderId, Money amount) {
    Account account = getAccount(accountId);
    account.authorize(orderId, amount, now());
    accountEventStore.append(account);
  }

  @Transactional(propagation = Propagation.MANDATORY)
  public void reverseAuthorization(UUID accountId, UUID orderId, Money amount) {
    Account account = getAccount(accountId);
    account.reverseAuthorization(orderId, amount, now());
    accountEventStore.append(account);
  }

  @Transactional(propagation = Propagation.MANDATORY)
  public void reviseAuthorization(UUID accountId, UUID orderId, Money amount) {
    Account account = getAccount(accountId);
    account.reviseAuthorization(orderId, amount, now());
    accountEventStore.append(account);
  }

  private Account getAccount(UUID accountId) {
    return accountEventStore
      .findAccount(accountId)
      .orElseThrow(() -> new AccountNotFoundException(accountId));
  }

  // Event times keep milliseconds, as in the events that the TypeScript service stored.
  private Instant now() {
    return clock.instant().truncatedTo(ChronoUnit.MILLIS);
  }
}
