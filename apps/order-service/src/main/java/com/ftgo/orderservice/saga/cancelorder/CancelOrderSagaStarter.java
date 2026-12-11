package com.ftgo.orderservice.saga.cancelorder;

import com.ftgo.orderservice.order.domainevents.OrderCancellationRequested;
import com.ftgo.orderservice.order.entities.Order;
import com.ftgo.orderservice.saga.SagaOrchestrator;
import com.ftgo.orderservice.saga.command.Amount;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class CancelOrderSagaStarter {

  private final SagaOrchestrator orchestrator;
  private final CancelOrderSaga cancelOrderSaga;

  @EventListener
  void on(OrderCancellationRequested event) {
    Order order = event.order();
    orchestrator.start(
      cancelOrderSaga,
      new CancelOrderSagaData(order.getId(), order.getConsumerId(), Amount.of(order.total()))
    );
  }
}
