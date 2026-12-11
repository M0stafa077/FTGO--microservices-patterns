package com.ftgo.orderservice.saga;

public sealed interface SagaAction<D> permits ParticipantCommand, LocalAction {}
