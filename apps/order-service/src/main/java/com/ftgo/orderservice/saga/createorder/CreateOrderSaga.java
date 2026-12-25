package com.ftgo.orderservice.saga.createorder;

import com.ftgo.orderservice.order.OrderService;
import com.ftgo.orderservice.order.RejectionReason;
import com.ftgo.orderservice.saga.LocalAction;
import com.ftgo.orderservice.saga.ParticipantCommand;
import com.ftgo.orderservice.saga.SagaDefinition;
import com.ftgo.orderservice.saga.SagaStep;
import com.ftgo.orderservice.saga.command.Authorize;
import com.ftgo.orderservice.saga.command.CreateTicket;
import com.ftgo.orderservice.saga.command.TicketReference;
import com.ftgo.orderservice.saga.command.ValidateOrderByConsumer;
import com.ftgo.orderservice.saga.reply.CreateTicketReply;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
class CreateOrderSaga implements SagaDefinition<CreateOrderSagaData> {

  private static final String SAGA_TYPE = "CreateOrderSaga";
  private static final String CONSUMER_COMMANDS = "consumer-service.commands";
  private static final String KITCHEN_COMMANDS = "kitchen-service.commands";
  private static final String ACCOUNTING_COMMANDS = "accounting-service.commands";

  private final List<SagaStep<CreateOrderSagaData>> steps;

  CreateOrderSaga(OrderService orderService) {
    this.steps = List.of(
      rejection(orderService),
      consumerValidation(),
      ticketCreation(),
      authorization(),
      ticketConfirmation(),
      approval(orderService)
    );
  }

  @Override
  public String sagaType() {
    return SAGA_TYPE;
  }

  @Override
  public Class<CreateOrderSagaData> dataType() {
    return CreateOrderSagaData.class;
  }

  @Override
  public List<SagaStep<CreateOrderSagaData>> steps() {
    return steps;
  }

  private static SagaStep<CreateOrderSagaData> rejection(OrderService orderService) {
    return SagaStep.compensateWith(
      new LocalAction<>(data -> orderService.rejectOrder(data.orderId(), data.rejectionReason()))
    );
  }

  private static SagaStep<CreateOrderSagaData> consumerValidation() {
    return SagaStep.invoke(
      ParticipantCommand.<CreateOrderSagaData>send(
        CONSUMER_COMMANDS,
        "ValidateOrderByConsumer",
        data -> new ValidateOrderByConsumer(data.consumerId(), data.orderId(), data.orderTotal())
      )
    ).onFailure(data -> data.withRejectionReason(RejectionReason.CONSUMER_NOT_VERIFIED));
  }

  private static SagaStep<CreateOrderSagaData> ticketCreation() {
    ParticipantCommand<CreateOrderSagaData> createTicket =
      ParticipantCommand.<CreateOrderSagaData>send(KITCHEN_COMMANDS, "CreateTicket", data ->
        new CreateTicket(
          data.orderId(),
          data.consumerId(),
          data.restaurantId(),
          data.ticketDetails()
        )
      ).withReply(CreateTicketReply.class, (data, reply) -> data.withTicketId(reply.ticketId()));
    return SagaStep.invoke(createTicket)
      .withCompensation(
        ParticipantCommand.send(KITCHEN_COMMANDS, "CancelCreateTicket", CreateOrderSaga::ticketOf)
      )
      .onFailure(data -> data.withRejectionReason(RejectionReason.ITEMS_UNAVAILABLE));
  }

  private static SagaStep<CreateOrderSagaData> authorization() {
    return SagaStep.invoke(
      ParticipantCommand.<CreateOrderSagaData>send(ACCOUNTING_COMMANDS, "Authorize", data ->
        new Authorize(data.consumerId(), data.orderId(), data.orderTotal())
      )
    ).onFailure(data -> data.withRejectionReason(RejectionReason.PAYMENT_DECLINED));
  }

  private static SagaStep<CreateOrderSagaData> ticketConfirmation() {
    return SagaStep.invoke(
      ParticipantCommand.send(KITCHEN_COMMANDS, "ConfirmCreateTicket", CreateOrderSaga::ticketOf)
    ).retriable();
  }

  private static SagaStep<CreateOrderSagaData> approval(OrderService orderService) {
    return SagaStep.<CreateOrderSagaData>invoke(
      new LocalAction<>(data -> orderService.approveOrder(data.orderId()))
    ).retriable();
  }

  private static TicketReference ticketOf(CreateOrderSagaData data) {
    if (data.ticketId() == null) {
      throw new MissingTicketException(data.orderId());
    }
    return new TicketReference(data.ticketId());
  }
}
