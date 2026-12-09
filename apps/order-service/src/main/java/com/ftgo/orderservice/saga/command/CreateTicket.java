package com.ftgo.orderservice.saga.command;

import java.util.UUID;

public record CreateTicket(
  UUID orderId,
  UUID consumerId,
  UUID restaurantId,
  TicketDetails ticketDetails
) {}
