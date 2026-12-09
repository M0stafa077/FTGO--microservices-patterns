package com.ftgo.orderservice.saga;

sealed interface SagaAction<D> permits ParticipantCommand, LocalAction {}
