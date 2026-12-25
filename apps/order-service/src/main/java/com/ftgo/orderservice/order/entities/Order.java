package com.ftgo.orderservice.order.entities;

import com.ftgo.orderservice.money.Money;
import com.ftgo.orderservice.order.OrderState;
import com.ftgo.orderservice.order.RejectionReason;
import com.ftgo.orderservice.order.RequestedLineItem;
import com.ftgo.orderservice.order.domainevents.OrderApproved;
import com.ftgo.orderservice.order.domainevents.OrderCancellationRequested;
import com.ftgo.orderservice.order.domainevents.OrderCancelled;
import com.ftgo.orderservice.order.domainevents.OrderPlaced;
import com.ftgo.orderservice.order.domainevents.OrderRejected;
import com.ftgo.orderservice.order.domainevents.OrderRevised;
import com.ftgo.orderservice.order.domainevents.OrderRevisionProposed;
import com.ftgo.orderservice.order.exceptions.DeliveryTimeInPastException;
import com.ftgo.orderservice.order.exceptions.DuplicateLineItemException;
import com.ftgo.orderservice.order.exceptions.IllegalStateTransitionException;
import com.ftgo.orderservice.order.exceptions.UnknownLineItemException;
import com.ftgo.orderservice.order.exceptions.UnknownMenuItemException;
import com.ftgo.orderservice.restaurant.MenuItem;
import com.ftgo.orderservice.restaurant.Restaurant;
import com.ftgo.platform.exception.InvalidInputException;
import jakarta.persistence.AttributeOverride;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.AbstractAggregateRoot;

@Entity
@Table(name = "orders")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Order extends AbstractAggregateRoot<Order> {

  private static final int MAX_LINE_ITEMS = 50;

  @Id
  private UUID id;

  private UUID consumerId;

  private UUID restaurantId;

  private String restaurantName;

  @Enumerated(EnumType.STRING)
  private OrderState state;

  @Enumerated(EnumType.STRING)
  private @Nullable RejectionReason rejectionReason;

  @Embedded
  @AttributeOverride(name = "address.street1", column = @Column(name = "delivery_street1"))
  @AttributeOverride(name = "address.street2", column = @Column(name = "delivery_street2"))
  @AttributeOverride(name = "address.city", column = @Column(name = "delivery_city"))
  @AttributeOverride(name = "address.state", column = @Column(name = "delivery_state"))
  @AttributeOverride(name = "address.zip", column = @Column(name = "delivery_zip"))
  @AttributeOverride(name = "time", column = @Column(name = "delivery_time"))
  private DeliveryInformation deliveryInformation;

  @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
  @OrderBy("position")
  private List<OrderLineItem> lineItems = new ArrayList<>();

  private Instant createdAt;

  private Instant updatedAt;

  @Version
  @Getter(AccessLevel.NONE)
  private @Nullable Integer version;

  private Order(
    UUID consumerId,
    Restaurant restaurant,
    DeliveryInformation deliveryInformation,
    Instant now
  ) {
    this.id = UUID.randomUUID();
    this.consumerId = consumerId;
    this.restaurantId = restaurant.getId();
    this.restaurantName = restaurant.getName();
    this.state = OrderState.APPROVAL_PENDING;
    this.deliveryInformation = deliveryInformation;
    this.createdAt = now;
    this.updatedAt = now;
  }

  public static Order place(
    UUID consumerId,
    Restaurant restaurant,
    List<RequestedLineItem> requestedLineItems,
    DeliveryInformation deliveryInformation,
    Instant now
  ) {
    Instant placedAt = now.truncatedTo(ChronoUnit.MILLIS);
    if (!deliveryInformation.isLaterThan(placedAt)) {
      throw new DeliveryTimeInPastException();
    }
    Order order = new Order(consumerId, restaurant, deliveryInformation, placedAt);
    order.addLineItems(restaurant, requestedLineItems);
    order.registerEvent(new OrderPlaced(order));
    return order;
  }

  public List<OrderLineItem> getLineItems() {
    return List.copyOf(lineItems);
  }

  public Money total() {
    return sum(lineItems.stream().map(OrderLineItem::total));
  }

  public boolean isPlacedBy(UUID consumer) {
    return consumerId.equals(consumer);
  }

  public void approve(Instant now) {
    move(OrderState.APPROVAL_PENDING, OrderState.APPROVED, now);
    registerEvent(new OrderApproved(this));
  }

  public void reject(@Nullable RejectionReason reason, Instant now) {
    move(OrderState.APPROVAL_PENDING, OrderState.REJECTED, now);
    rejectionReason = reason;
    registerEvent(new OrderRejected(this));
  }

  public void cancel(Instant now) {
    move(OrderState.APPROVED, OrderState.CANCEL_PENDING, now);
    registerEvent(new OrderCancellationRequested(this));
  }

  public void undoCancel(Instant now) {
    move(OrderState.CANCEL_PENDING, OrderState.APPROVED, now);
  }

  public void confirmCancel(Instant now) {
    move(OrderState.CANCEL_PENDING, OrderState.CANCELLED, now);
    registerEvent(new OrderCancelled(this));
  }

  public void revise(List<RequestedLineItem> revisions, Instant now) {
    verifyRevisions(revisions);
    Money revisedTotal = sum(lineItems.stream().map(lineItem -> lineItem.totalAfter(revisions)));
    move(OrderState.APPROVED, OrderState.REVISION_PENDING, now);
    registerEvent(new OrderRevisionProposed(this, List.copyOf(revisions), revisedTotal));
  }

  public void undoRevision(Instant now) {
    move(OrderState.REVISION_PENDING, OrderState.APPROVED, now);
  }

  public void confirmRevision(List<RequestedLineItem> revisions, Instant now) {
    verifyRevisions(revisions);
    move(OrderState.REVISION_PENDING, OrderState.APPROVED, now);
    for (RequestedLineItem revision : revisions) {
      lineItemFor(revision.menuItemId()).changeQuantity(revision.quantity());
    }
    registerEvent(new OrderRevised(this));
  }

  private void verifyRevisions(List<RequestedLineItem> revisions) {
    verifyUnique(revisions.stream().map(RequestedLineItem::menuItemId).toList());
    for (RequestedLineItem revision : revisions) {
      lineItemFor(revision.menuItemId());
    }
    for (RequestedLineItem revision : revisions) {
      OrderLineItem.checkQuantity(revision.quantity());
    }
  }

  private OrderLineItem lineItemFor(String menuItemId) {
    return lineItems
      .stream()
      .filter(lineItem -> lineItem.getMenuItemId().equals(menuItemId))
      .findFirst()
      .orElseThrow(() -> new UnknownLineItemException(menuItemId));
  }

  private static Money sum(Stream<Money> amounts) {
    return amounts
      .reduce(Money::add)
      .orElseThrow(() -> new IllegalStateException("An order has at least one line item"));
  }

  private void move(OrderState source, OrderState target, Instant now) {
    if (state != source) {
      throw new IllegalStateTransitionException(id, state, target);
    }
    state = target;
    updatedAt = now.truncatedTo(ChronoUnit.MILLIS);
  }

  private void addLineItems(Restaurant restaurant, List<RequestedLineItem> requestedLineItems) {
    for (RequestedLineItem requested : requestedLineItems) {
      MenuItem menuItem = restaurant
        .findMenuItem(requested.menuItemId())
        .orElseThrow(() -> new UnknownMenuItemException(requested.menuItemId()));
      lineItems.add(OrderLineItem.of(this, lineItems.size(), menuItem, requested.quantity()));
    }
    if (lineItems.isEmpty() || lineItems.size() > MAX_LINE_ITEMS) {
      throw new InvalidInputException(
        "order.invalid_line_item_count",
        "An order must have 1 to " + MAX_LINE_ITEMS + " line items.",
        List.of()
      );
    }
    verifyUnique(lineItems.stream().map(OrderLineItem::getMenuItemId).toList());
  }

  private static void verifyUnique(List<String> menuItemIds) {
    Set<String> seen = new HashSet<>();
    for (String menuItemId : menuItemIds) {
      if (!seen.add(menuItemId)) {
        throw new DuplicateLineItemException(menuItemId);
      }
    }
  }
}
