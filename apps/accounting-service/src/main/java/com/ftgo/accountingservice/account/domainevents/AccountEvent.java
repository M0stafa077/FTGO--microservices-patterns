package com.ftgo.accountingservice.account.domainevents;

import java.time.Instant;
import java.util.UUID;

public sealed interface AccountEvent
  permits AccountAuthorized, AuthorizationReversed, AuthorizationRevised
{
  UUID orderId();

  Instant occurredAt();
}
