package com.ftgo.orderservice.saga.command;

public record TicketLineItem(String menuItemId, String name, int quantity) {}
