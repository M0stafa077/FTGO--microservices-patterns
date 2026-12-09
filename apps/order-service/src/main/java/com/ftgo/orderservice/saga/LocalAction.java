package com.ftgo.orderservice.saga;

import java.util.function.Consumer;

record LocalAction<D>(Consumer<D> work) implements SagaAction<D> {}
