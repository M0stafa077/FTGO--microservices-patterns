package com.ftgo.orderservice.order;

import com.ftgo.orderservice.messaging.Outbox;
import com.ftgo.orderservice.messaging.OutgoingMessage;
import com.ftgo.orderservice.money.Money;
import com.ftgo.orderservice.order.domainevents.OrderApproved;
import com.ftgo.orderservice.order.domainevents.OrderCancelled;
import com.ftgo.orderservice.order.domainevents.OrderPlaced;
import com.ftgo.orderservice.order.domainevents.OrderRejected;
import com.ftgo.orderservice.order.domainevents.OrderRevised;
import com.ftgo.orderservice.order.entities.Address;
import com.ftgo.orderservice.order.entities.Order;
import com.ftgo.orderservice.order.entities.OrderLineItem;
import com.ftgo.orderservice.order.event.Amount;
import com.ftgo.orderservice.order.event.DeliveryAddress;
import com.ftgo.orderservice.order.event.LineItem;
import com.ftgo.orderservice.order.event.OrderCreated;
import com.ftgo.orderservice.order.event.OrderDetails;
import com.ftgo.orderservice.order.event.OrderReference;
import com.ftgo.orderservice.order.event.RevisedOrder;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class OrderEventPublisher {

  private static final String TOPIC = "order.events";
  private static final String AGGREGATE_TYPE = "Order";
  private static final String ORDER_CREATED = "OrderCreated";
  private static final String ORDER_AUTHORIZED = "OrderAuthorized";
  private static final String ORDER_REJECTED = "OrderRejected";
  private static final String ORDER_CANCELLED = "OrderCancelled";
  private static final String ORDER_REVISED = "OrderRevised";

  private final Outbox outbox;

  @EventListener
  @org.springframework.core.annotation.Order(Ordered.HIGHEST_PRECEDENCE)
  void on(OrderPlaced event) {
    Order order = event.order();
    outbox.append(
      OutgoingMessage.event(
        TOPIC,
        ORDER_CREATED,
        AGGREGATE_TYPE,
        order.getId().toString(),
        orderCreatedOf(order)
      )
    );
  }

  @EventListener
  void on(OrderApproved event) {
    appendReference(ORDER_AUTHORIZED, event.order());
  }

  @EventListener
  void on(OrderRejected event) {
    appendReference(ORDER_REJECTED, event.order());
  }

  @EventListener
  void on(OrderCancelled event) {
    appendReference(ORDER_CANCELLED, event.order());
  }

  @EventListener
  void on(OrderRevised event) {
    Order order = event.order();
    outbox.append(
      OutgoingMessage.event(
        TOPIC,
        ORDER_REVISED,
        AGGREGATE_TYPE,
        order.getId().toString(),
        revisedOrderOf(order)
      )
    );
  }

  private void appendReference(String type, Order order) {
    outbox.append(
      OutgoingMessage.event(
        TOPIC,
        type,
        AGGREGATE_TYPE,
        order.getId().toString(),
        new OrderReference(order.getId())
      )
    );
  }

  private static OrderCreated orderCreatedOf(Order order) {
    OrderDetails details = new OrderDetails(
      order.getConsumerId(),
      order.getRestaurantId(),
      lineItemsOf(order),
      amountOf(order.total())
    );
    return new OrderCreated(
      order.getId(),
      details,
      deliveryAddressOf(order.getDeliveryInformation().getAddress()),
      order.getRestaurantName()
    );
  }

  private static RevisedOrder revisedOrderOf(Order order) {
    return new RevisedOrder(order.getId(), lineItemsOf(order), amountOf(order.total()));
  }

  private static List<LineItem> lineItemsOf(Order order) {
    return order.getLineItems().stream().map(OrderEventPublisher::lineItemOf).toList();
  }

  private static LineItem lineItemOf(OrderLineItem lineItem) {
    return new LineItem(
      lineItem.getMenuItemId(),
      lineItem.getName(),
      amountOf(lineItem.getPrice()),
      lineItem.getQuantity()
    );
  }

  private static DeliveryAddress deliveryAddressOf(Address address) {
    return new DeliveryAddress(
      address.getStreet1(),
      address.getStreet2(),
      address.getCity(),
      address.getState(),
      address.getZip()
    );
  }

  private static Amount amountOf(Money money) {
    return new Amount(money.getAmount(), money.getCurrency());
  }
}
