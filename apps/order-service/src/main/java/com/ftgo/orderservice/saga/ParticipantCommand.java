package com.ftgo.orderservice.saga;

import java.util.function.BiFunction;
import java.util.function.Function;
import org.jspecify.annotations.Nullable;

public record ParticipantCommand<D>(
  String topic,
  String type,
  Function<D, ?> payloadOf,
  @Nullable ReplyMapping<D, ?> replyMapping
) implements SagaAction<D> {
  public static <D> ParticipantCommand<D> send(
    String topic,
    String type,
    Function<D, ?> payloadOf
  ) {
    return new ParticipantCommand<>(topic, type, payloadOf, null);
  }

  public <R> ParticipantCommand<D> withReply(Class<R> replyType, BiFunction<D, R, D> apply) {
    return new ParticipantCommand<>(topic, type, payloadOf, new ReplyMapping<>(replyType, apply));
  }
}
