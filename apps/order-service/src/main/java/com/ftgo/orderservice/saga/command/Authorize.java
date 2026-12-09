package com.ftgo.orderservice.saga.command;

import java.util.UUID;

public record Authorize(UUID consumerId, UUID orderId, Amount orderTotal) {}
