package com.ftgo.accountingservice.account.command;

import java.util.UUID;

public record AuthorizationPayload(UUID consumerId, UUID orderId, OrderTotal orderTotal) {}
