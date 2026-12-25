package com.ftgo.orderservice.saga.createorder;

import com.ftgo.orderservice.order.domainevents.OrderPlaced;
import com.ftgo.orderservice.order.entities.Order;
import com.ftgo.orderservice.order.entities.OrderLineItem;
import com.ftgo.orderservice.saga.SagaOrchestrator;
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
      Amount.of(order.total()),
      null,
      null
    );
  }

  private static TicketLineItem ticketLineItemOf(OrderLineItem lineItem) {
    return new TicketLineItem(lineItem.getMenuItemId(), lineItem.getName(), lineItem.getQuantity());
  }
}
