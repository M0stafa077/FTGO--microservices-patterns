package com.ftgo.orderservice.saga.reviseorder;

import com.ftgo.orderservice.saga.command.Amount;
import com.ftgo.orderservice.saga.command.RevisedLineItem;
import java.util.List;
import java.util.UUID;

record ReviseOrderSagaData(
  UUID orderId,
  UUID consumerId,
  List<RevisedLineItem> revisedLineItems,
  Amount revisedOrderTotal
) {}
