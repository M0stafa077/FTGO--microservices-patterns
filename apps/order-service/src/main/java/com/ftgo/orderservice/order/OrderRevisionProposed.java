package com.ftgo.orderservice.order;

import com.ftgo.orderservice.money.Money;
import java.util.List;

public record OrderRevisionProposed(
  Order order,
  List<RequestedLineItem> revisions,
  Money revisedTotal
) {}
