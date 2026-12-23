package com.ftgo.accountingservice.account.entities;

import com.ftgo.accountingservice.account.domainevents.AccountAuthorized;
import com.ftgo.accountingservice.account.domainevents.AccountEvent;
import com.ftgo.accountingservice.account.domainevents.AuthorizationReversed;
import com.ftgo.accountingservice.account.domainevents.AuthorizationRevised;
import com.ftgo.accountingservice.account.exceptions.AuthorizationNotFoundException;
import com.ftgo.accountingservice.money.Money;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class Account {

  @Getter
  private final UUID id;

  @Getter
  private final Instant openedAt;

  // The version of the last stored event. It is 0 for an account that is not stored yet.
  @Getter
  private final int version;

  private final Map<UUID, Authorization> authorizations = new HashMap<>();
  private final List<AccountEvent> newEvents = new ArrayList<>();

  public static Account open(UUID id, Instant now) {
    return new Account(id, now, 0);
  }

  public static Account replay(UUID id, Instant openedAt, List<AccountEvent> history) {
    // The event that opened the account has version 1, and the history holds the events after it.
    Account account = new Account(id, openedAt, history.size() + 1);
    history.forEach(account::apply);
    return account;
  }

  public void authorize(UUID orderId, Money amount, Instant now) {
    Authorization existing = authorizations.get(orderId);
    if (existing == null) {
      record(new AccountAuthorized(orderId, amount, now));
      return;
    }

    existing.verifyActive();
    existing.verifyAmount(amount);
  }

  public void reverseAuthorization(UUID orderId, Money amount, Instant now) {
    Authorization authorization = authorizationFor(orderId);
    if (authorization.isReversed()) {
      return;
    }

    authorization.verifyAmount(amount);
    record(new AuthorizationReversed(orderId, now));
  }

  public void reviseAuthorization(UUID orderId, Money amount, Instant now) {
    Authorization authorization = authorizationFor(orderId);
    authorization.verifyActive();
    if (authorization.amount().equals(amount)) {
      return;
    }

    record(new AuthorizationRevised(orderId, amount, now));
  }

  public Authorization authorizationFor(UUID orderId) {
    Authorization authorization = authorizations.get(orderId);
    if (authorization == null) {
      throw new AuthorizationNotFoundException(orderId);
    }
    return authorization;
  }

  public List<AccountEvent> getNewEvents() {
    return List.copyOf(newEvents);
  }

  private void record(AccountEvent event) {
    apply(event);
    newEvents.add(event);
  }

  private void apply(AccountEvent event) {
    UUID orderId = event.orderId();
    Authorization changed = switch (event) {
      case AccountAuthorized authorized -> Authorization.granted(orderId, authorized.amount());
      case AuthorizationReversed reversed -> authorizationFor(orderId).reversed();
      case AuthorizationRevised revised -> authorizationFor(orderId).revisedTo(revised.amount());
    };
    authorizations.put(orderId, changed);
  }
}
