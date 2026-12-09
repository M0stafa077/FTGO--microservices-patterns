package com.ftgo.orderservice.saga.command;

import java.util.List;
import java.util.UUID;

public record TicketRevision(UUID ticketId, List<RevisedLineItem> revisedLineItems) {}
