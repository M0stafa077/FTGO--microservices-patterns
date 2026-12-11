package com.ftgo.orderservice.order.entities;

import com.ftgo.orderservice.exception.InvalidInputException;
import com.ftgo.orderservice.money.Money;
import com.ftgo.orderservice.order.RequestedLineItem;
import com.ftgo.orderservice.restaurant.MenuItem;
import jakarta.persistence.AttributeOverride;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.Table;
import java.util.List;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "order_line_items")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class OrderLineItem {

  private static final int MAX_QUANTITY = 100;

  @EmbeddedId
  @Getter(AccessLevel.NONE)
  private OrderLineItemId id;

  @MapsId("orderId")
  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "order_id")
  @Getter(AccessLevel.PACKAGE)
  private Order order;

  private int position;

  private String name;

  @Embedded
  @AttributeOverride(name = "amount", column = @Column(name = "price_amount"))
  @AttributeOverride(name = "currency", column = @Column(name = "price_currency"))
  private Money price;

  private int quantity;

  private OrderLineItem(Order order, int position, MenuItem menuItem, int quantity) {
    this.id = new OrderLineItemId(order.getId(), menuItem.getId());
    this.order = order;
    this.position = position;
    this.name = menuItem.getName();
    this.price = menuItem.getPrice();
    this.quantity = quantity;
  }

  static OrderLineItem of(Order order, int position, MenuItem menuItem, int quantity) {
    checkQuantity(quantity);
    return new OrderLineItem(order, position, menuItem, quantity);
  }

  static void checkQuantity(int quantity) {
    if (quantity < 1 || quantity > MAX_QUANTITY) {
      throw new InvalidInputException(
        "order.invalid_quantity",
        "A line item quantity must be 1 to " + MAX_QUANTITY + ".",
        List.of()
      );
    }
  }

  public String getMenuItemId() {
    return id.menuItemId();
  }

  public Money total() {
    return price.multiply(quantity);
  }

  Money totalAfter(List<RequestedLineItem> revisions) {
    return price.multiply(quantityAfter(revisions));
  }

  void changeQuantity(int newQuantity) {
    checkQuantity(newQuantity);
    this.quantity = newQuantity;
  }

  private int quantityAfter(List<RequestedLineItem> revisions) {
    return revisions
      .stream()
      .filter(revision -> revision.menuItemId().equals(getMenuItemId()))
      .mapToInt(RequestedLineItem::quantity)
      .findFirst()
      .orElse(quantity);
  }
}
