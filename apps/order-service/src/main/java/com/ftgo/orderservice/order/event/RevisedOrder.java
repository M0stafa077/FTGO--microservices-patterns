package com.ftgo.orderservice.order.event;

import java.util.List;
import java.util.UUID;

public record RevisedOrder(UUID orderId, List<LineItem> lineItems, Amount orderTotal) {}
