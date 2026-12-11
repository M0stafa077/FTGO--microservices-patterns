package com.ftgo.orderservice.saga;

import java.util.function.BiFunction;

public record ReplyMapping<D, R>(Class<R> replyType, BiFunction<D, R, D> apply) {}
