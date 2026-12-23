package com.ftgo.accountingservice.account.domainevents;

import java.time.Instant;
import java.util.UUID;

public record AuthorizationReversed(UUID orderId, Instant occurredAt) implements AccountEvent {}
