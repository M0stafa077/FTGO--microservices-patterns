package com.ftgo.orderservice.saga;

import com.ftgo.orderservice.money.Money;
import com.ftgo.orderservice.order.Order;
import com.ftgo.orderservice.order.OrderLineItem;
import com.ftgo.orderservice.order.OrderPlaced;
import com.ftgo.orderservice.saga.command.Amount;
import com.ftgo.orderservice.saga.command.TicketDetails;
import com.ftgo.orderservice.saga.command.TicketLineItem;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class CreateOrderSagaStarter {

  private final SagaOrchestrator orchestrator;
  private final CreateOrderSaga createOrderSaga;

  @EventListener
  @org.springframework.core.annotation.Order(Ordered.LOWEST_PRECEDENCE)
  void on(OrderPlaced event) {
    orchestrator.start(createOrderSaga, dataOf(event.order()));
  }

  private static CreateOrderSagaData dataOf(Order order) {
    TicketDetails ticketDetails = new TicketDetails(
      order.getLineItems().stream().map(CreateOrderSagaStarter::ticketLineItemOf).toList()
    );
    return new CreateOrderSagaData(
      order.getId(),
      order.getConsumerId(),
      order.getRestaurantId(),
      ticketDetails,
      amountOf(order.total()),
      null
    );
  }

  private static TicketLineItem ticketLineItemOf(OrderLineItem lineItem) {
    return new TicketLineItem(lineItem.getMenuItemId(), lineItem.getName(), lineItem.getQuantity());
  }

  private static Amount amountOf(Money money) {
    return new Amount(money.getAmount(), money.getCurrency());
  }
}
