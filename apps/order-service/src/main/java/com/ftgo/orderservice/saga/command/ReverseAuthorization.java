package com.ftgo.orderservice.saga.command;

import java.util.UUID;

public record ReverseAuthorization(UUID consumerId, UUID orderId, Amount orderTotal) {}
