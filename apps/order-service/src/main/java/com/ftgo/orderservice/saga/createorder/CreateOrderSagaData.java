package com.ftgo.orderservice.saga.createorder;

import com.ftgo.orderservice.saga.command.Amount;
import com.ftgo.orderservice.saga.command.TicketDetails;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

record CreateOrderSagaData(
  UUID orderId,
  UUID consumerId,
  UUID restaurantId,
  TicketDetails ticketDetails,
  Amount orderTotal,
  @Nullable UUID ticketId
) {
  CreateOrderSagaData withTicketId(UUID newTicketId) {
    return new CreateOrderSagaData(
      orderId,
      consumerId,
      restaurantId,
      ticketDetails,
      orderTotal,
      newTicketId
    );
  }
}
