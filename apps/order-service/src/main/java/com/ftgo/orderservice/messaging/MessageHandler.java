package com.ftgo.orderservice.messaging;

import java.util.function.Consumer;

public record MessageHandler<T>(String type, Class<T> payloadType, Consumer<T> work) {}
