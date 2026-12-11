package com.ftgo.orderservice.order.domainevents;

import com.ftgo.orderservice.order.entities.Order;

public record OrderRejected(Order order) {}
