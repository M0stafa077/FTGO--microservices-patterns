package com.ftgo.platform.messaging;

import java.util.UUID;

public record IncomingMessage<T>(UUID messageId, String type, String correlationId, T payload) {}
