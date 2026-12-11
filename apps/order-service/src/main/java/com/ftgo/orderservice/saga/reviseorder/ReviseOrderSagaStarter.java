package com.ftgo.orderservice.saga.reviseorder;

import com.ftgo.orderservice.order.domainevents.OrderRevisionProposed;
import com.ftgo.orderservice.order.entities.Order;
import com.ftgo.orderservice.saga.SagaOrchestrator;
import com.ftgo.orderservice.saga.command.Amount;
import com.ftgo.orderservice.saga.command.RevisedLineItem;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class ReviseOrderSagaStarter {

  private final SagaOrchestrator orchestrator;
  private final ReviseOrderSaga reviseOrderSaga;

  @EventListener
  void on(OrderRevisionProposed event) {
    Order order = event.order();
    ReviseOrderSagaData data = new ReviseOrderSagaData(
      order.getId(),
      order.getConsumerId(),
      event
        .revisions()
        .stream()
        .map(revision -> new RevisedLineItem(revision.menuItemId(), revision.quantity()))
        .toList(),
      Amount.of(event.revisedTotal())
    );
    orchestrator.start(reviseOrderSaga, data);
  }
}
