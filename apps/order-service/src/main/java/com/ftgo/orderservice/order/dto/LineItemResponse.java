package com.ftgo.orderservice.order.dto;

import com.ftgo.orderservice.order.OrderLineItem;

public record LineItemResponse(String menuItemId, String name, MoneyResponse price, int quantity) {
  public static LineItemResponse of(OrderLineItem lineItem) {
    return new LineItemResponse(
      lineItem.getMenuItemId(),
      lineItem.getName(),
      MoneyResponse.of(lineItem.getPrice()),
      lineItem.getQuantity()
    );
  }
}
