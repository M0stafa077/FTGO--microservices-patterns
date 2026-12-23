package com.ftgo.accountingservice.account.domainevents;

import com.ftgo.accountingservice.money.Money;
import java.time.Instant;
import java.util.UUID;

public record AccountAuthorized(
  UUID orderId,
  Money amount,
  Instant occurredAt
) implements AccountEvent {}
