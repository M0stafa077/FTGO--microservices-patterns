package com.ftgo.accountingservice.account.event;

import java.util.UUID;

public record ConsumerCreated(UUID consumerId, ConsumerName name) {}
