package com.ftgo.orderservice.order.entities;

import jakarta.persistence.Embeddable;
import java.util.UUID;

@Embeddable
public record OrderLineItemId(UUID orderId, String menuItemId) {}
