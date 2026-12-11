package com.ftgo.orderservice.order.domainevents;

import com.ftgo.orderservice.money.Money;
import com.ftgo.orderservice.order.RequestedLineItem;
import com.ftgo.orderservice.order.entities.Order;
import java.util.List;

public record OrderRevisionProposed(
  Order order,
  List<RequestedLineItem> revisions,
  Money revisedTotal
) {}
