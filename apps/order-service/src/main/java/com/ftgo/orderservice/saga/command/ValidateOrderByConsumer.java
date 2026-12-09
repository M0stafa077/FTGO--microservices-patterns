package com.ftgo.orderservice.saga.command;

import java.util.UUID;

public record ValidateOrderByConsumer(UUID consumerId, UUID orderId, Amount orderTotal) {}
