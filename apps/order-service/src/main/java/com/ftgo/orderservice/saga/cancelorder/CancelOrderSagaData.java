package com.ftgo.orderservice.saga.cancelorder;

import com.ftgo.orderservice.saga.command.Amount;
import java.util.UUID;

record CancelOrderSagaData(UUID orderId, UUID consumerId, Amount orderTotal) {}
