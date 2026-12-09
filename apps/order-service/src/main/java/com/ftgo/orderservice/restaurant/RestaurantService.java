package com.ftgo.orderservice.restaurant;

import java.time.Clock;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class RestaurantService {

  private final RestaurantRepository restaurantRepository;
  private final Clock clock;

  @Transactional(propagation = Propagation.MANDATORY)
  public Optional<Restaurant> findRestaurant(UUID id) {
    return restaurantRepository.findById(id);
  }

  @Transactional(propagation = Propagation.MANDATORY)
  public void addRestaurant(UUID id, String name, List<MenuItem> menuItems) {
    Restaurant restaurant = Restaurant.replicate(id, name, menuItems, clock.instant());
    if (restaurantRepository.existsById(id)) {
      return;
    }
    restaurantRepository.save(restaurant);
  }

  @Transactional(propagation = Propagation.MANDATORY)
  public void reviseMenu(UUID id, List<MenuItem> menuItems) {
    Restaurant restaurant = restaurantRepository
      .findById(id)
      .orElseThrow(() -> new RestaurantNotReplicatedException(id));
    restaurant.reviseMenu(menuItems, clock.instant());
  }
}
