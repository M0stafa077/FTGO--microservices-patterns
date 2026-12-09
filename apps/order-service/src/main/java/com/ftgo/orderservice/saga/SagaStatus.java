package com.ftgo.orderservice.saga;

enum SagaStatus {
  RUNNING,
  COMPLETED,
  COMPENSATED,
  FAILED,
}
