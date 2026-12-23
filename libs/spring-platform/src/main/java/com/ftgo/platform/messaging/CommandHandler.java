package com.ftgo.platform.messaging;

import java.util.function.Consumer;

public record CommandHandler<T>(
  String type,
  Class<T> payloadType,
  String replyType,
  Consumer<T> work
) {}
