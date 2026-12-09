package com.ftgo.orderservice.saga.command;

import java.util.UUID;

public record ReviseAuthorization(UUID consumerId, UUID orderId, Amount orderTotal) {}
