package com.ftgo.orderservice.saga.cancelorder;

import com.ftgo.orderservice.order.OrderService;
import com.ftgo.orderservice.saga.LocalAction;
import com.ftgo.orderservice.saga.ParticipantCommand;
import com.ftgo.orderservice.saga.SagaDefinition;
import com.ftgo.orderservice.saga.SagaStep;
import com.ftgo.orderservice.saga.command.ReverseAuthorization;
import com.ftgo.orderservice.saga.command.TicketReference;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
class CancelOrderSaga implements SagaDefinition<CancelOrderSagaData> {

  private static final String SAGA_TYPE = "CancelOrderSaga";
  private static final String KITCHEN_COMMANDS = "kitchen-service.commands";
  private static final String ACCOUNTING_COMMANDS = "accounting-service.commands";

  private final List<SagaStep<CancelOrderSagaData>> steps;

  CancelOrderSaga(OrderService orderService) {
    this.steps = List.of(
      cancelUndo(orderService),
      ticketCancelBegin(),
      authorizationReversal(),
      ticketCancelConfirmation(),
      cancelConfirmation(orderService)
    );
  }

  @Override
  public String sagaType() {
    return SAGA_TYPE;
  }

  @Override
  public Class<CancelOrderSagaData> dataType() {
    return CancelOrderSagaData.class;
  }

  @Override
  public List<SagaStep<CancelOrderSagaData>> steps() {
    return steps;
  }

  private static SagaStep<CancelOrderSagaData> cancelUndo(OrderService orderService) {
    return SagaStep.compensateWith(
      new LocalAction<>(data -> orderService.undoCancel(data.orderId()))
    );
  }

  private static SagaStep<CancelOrderSagaData> ticketCancelBegin() {
    return SagaStep.invoke(
      ParticipantCommand.send(KITCHEN_COMMANDS, "BeginCancelTicket", CancelOrderSaga::ticketOf)
    ).withCompensation(
      ParticipantCommand.send(KITCHEN_COMMANDS, "UndoBeginCancelTicket", CancelOrderSaga::ticketOf)
    );
  }

  private static SagaStep<CancelOrderSagaData> authorizationReversal() {
    return SagaStep.invoke(
      ParticipantCommand.<CancelOrderSagaData>send(
        ACCOUNTING_COMMANDS,
        "ReverseAuthorization",
        data -> new ReverseAuthorization(data.consumerId(), data.orderId(), data.orderTotal())
      )
    );
  }

  private static SagaStep<CancelOrderSagaData> ticketCancelConfirmation() {
    return SagaStep.invoke(
      ParticipantCommand.send(KITCHEN_COMMANDS, "ConfirmCancelTicket", CancelOrderSaga::ticketOf)
    ).retriable();
  }

  private static SagaStep<CancelOrderSagaData> cancelConfirmation(OrderService orderService) {
    return SagaStep.<CancelOrderSagaData>invoke(
      new LocalAction<>(data -> orderService.confirmCancel(data.orderId()))
    ).retriable();
  }

  private static TicketReference ticketOf(CancelOrderSagaData data) {
    return new TicketReference(data.orderId());
  }
}
