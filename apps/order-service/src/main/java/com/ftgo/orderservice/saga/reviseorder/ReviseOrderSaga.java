package com.ftgo.orderservice.saga.reviseorder;

import com.ftgo.orderservice.order.OrderService;
import com.ftgo.orderservice.order.RequestedLineItem;
import com.ftgo.orderservice.saga.LocalAction;
import com.ftgo.orderservice.saga.ParticipantCommand;
import com.ftgo.orderservice.saga.SagaDefinition;
import com.ftgo.orderservice.saga.SagaStep;
import com.ftgo.orderservice.saga.command.ReviseAuthorization;
import com.ftgo.orderservice.saga.command.TicketReference;
import com.ftgo.orderservice.saga.command.TicketRevision;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
class ReviseOrderSaga implements SagaDefinition<ReviseOrderSagaData> {

  private static final String SAGA_TYPE = "ReviseOrderSaga";
  private static final String KITCHEN_COMMANDS = "kitchen-service.commands";
  private static final String ACCOUNTING_COMMANDS = "accounting-service.commands";

  private final List<SagaStep<ReviseOrderSagaData>> steps;

  ReviseOrderSaga(OrderService orderService) {
    this.steps = List.of(
      revisionUndo(orderService),
      ticketRevisionBegin(),
      authorizationRevision(),
      ticketRevisionConfirmation(),
      revisionConfirmation(orderService)
    );
  }

  @Override
  public String sagaType() {
    return SAGA_TYPE;
  }

  @Override
  public Class<ReviseOrderSagaData> dataType() {
    return ReviseOrderSagaData.class;
  }

  @Override
  public List<SagaStep<ReviseOrderSagaData>> steps() {
    return steps;
  }

  private static SagaStep<ReviseOrderSagaData> revisionUndo(OrderService orderService) {
    return SagaStep.compensateWith(
      new LocalAction<>(data -> orderService.undoRevision(data.orderId()))
    );
  }

  private static SagaStep<ReviseOrderSagaData> ticketRevisionBegin() {
    return SagaStep.invoke(
      ParticipantCommand.send(KITCHEN_COMMANDS, "BeginReviseTicket", ReviseOrderSaga::revisionOf)
    ).withCompensation(
      ParticipantCommand.<ReviseOrderSagaData>send(
        KITCHEN_COMMANDS,
        "UndoBeginReviseTicket",
        data -> new TicketReference(data.orderId())
      )
    );
  }

  private static SagaStep<ReviseOrderSagaData> authorizationRevision() {
    return SagaStep.invoke(
      ParticipantCommand.<ReviseOrderSagaData>send(
        ACCOUNTING_COMMANDS,
        "ReviseAuthorization",
        data -> new ReviseAuthorization(data.consumerId(), data.orderId(), data.revisedOrderTotal())
      )
    );
  }

  private static SagaStep<ReviseOrderSagaData> ticketRevisionConfirmation() {
    return SagaStep.invoke(
      ParticipantCommand.send(KITCHEN_COMMANDS, "ConfirmReviseTicket", ReviseOrderSaga::revisionOf)
    ).retriable();
  }

  private static SagaStep<ReviseOrderSagaData> revisionConfirmation(OrderService orderService) {
    return SagaStep.<ReviseOrderSagaData>invoke(
      new LocalAction<>(data ->
        orderService.confirmRevision(data.orderId(), requestedLineItemsOf(data))
      )
    ).retriable();
  }

  private static TicketRevision revisionOf(ReviseOrderSagaData data) {
    return new TicketRevision(data.orderId(), data.revisedLineItems());
  }

  private static List<RequestedLineItem> requestedLineItemsOf(ReviseOrderSagaData data) {
    return data
      .revisedLineItems()
      .stream()
      .map(item -> new RequestedLineItem(item.menuItemId(), item.quantity()))
      .toList();
  }
}
