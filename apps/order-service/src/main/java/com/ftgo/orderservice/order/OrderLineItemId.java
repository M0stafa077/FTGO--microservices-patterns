package com.ftgo.orderservice.order;

import jakarta.persistence.Embeddable;
import java.util.UUID;

@Embeddable
public record OrderLineItemId(UUID orderId, String menuItemId) {}
