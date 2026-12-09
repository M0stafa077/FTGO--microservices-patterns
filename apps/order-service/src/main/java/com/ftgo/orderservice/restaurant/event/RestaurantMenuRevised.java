package com.ftgo.orderservice.restaurant.event;

import java.util.UUID;

public record RestaurantMenuRevised(UUID restaurantId, RestaurantMenu menu) {}
