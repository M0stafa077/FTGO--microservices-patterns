package com.ftgo.orderservice.restaurant;

import com.ftgo.orderservice.exception.ResourceNotFoundException;
import java.util.UUID;

public class RestaurantNotReplicatedException extends ResourceNotFoundException {

  public RestaurantNotReplicatedException(UUID id) {
    super(
      "restaurant.not_replicated",
      "Restaurant " + id + " is not in the replica. Its RestaurantCreated event is missing."
    );
  }
}
