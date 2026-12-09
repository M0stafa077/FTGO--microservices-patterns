package com.ftgo.orderservice.saga.command;

import java.util.List;

public record TicketDetails(List<TicketLineItem> lineItems) {
  public TicketDetails {
    lineItems = List.copyOf(lineItems);
  }
}
