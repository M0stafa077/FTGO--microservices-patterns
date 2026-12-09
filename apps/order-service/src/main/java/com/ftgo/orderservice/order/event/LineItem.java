package com.ftgo.orderservice.order.event;

public record LineItem(String menuItemId, String name, Amount price, int quantity) {}
