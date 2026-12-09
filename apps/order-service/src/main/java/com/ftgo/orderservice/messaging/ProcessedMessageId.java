package com.ftgo.orderservice.messaging;

import jakarta.persistence.Embeddable;
import java.util.UUID;

@Embeddable
public record ProcessedMessageId(String consumerGroup, UUID messageId) {}
