package com.ftgo.orderservice.order;

import com.ftgo.orderservice.exception.RuleViolationException;
import com.ftgo.orderservice.restaurant.Restaurant;
import com.ftgo.orderservice.restaurant.RestaurantService;
import com.ftgo.orderservice.security.Caller;
import java.time.Clock;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class OrderService {

  private final OrderRepository orderRepository;
  private final RestaurantService restaurantService;
  private final Clock clock;

  @Transactional
  public Order placeOrder(
    UUID consumerId,
    UUID restaurantId,
    List<RequestedLineItem> requestedLineItems,
    DeliveryInformation deliveryInformation
  ) {
    Restaurant restaurant = restaurantService
      .findRestaurant(restaurantId)
      .orElseThrow(() -> new UnknownRestaurantException(restaurantId));
    Order order = Order.place(
      consumerId,
      restaurant,
      requestedLineItems,
      deliveryInformation,
      clock.instant()
    );
    return orderRepository.save(order);
  }

  @Transactional(propagation = Propagation.MANDATORY, noRollbackFor = RuleViolationException.class)
  public void approveOrder(UUID orderId) {
    Order order = loadOrder(orderId);
    order.approve(clock.instant());
    orderRepository.save(order);
  }

  @Transactional(propagation = Propagation.MANDATORY, noRollbackFor = RuleViolationException.class)
  public void rejectOrder(UUID orderId) {
    Order order = loadOrder(orderId);
    order.reject(clock.instant());
    orderRepository.save(order);
  }

  @Transactional(readOnly = true)
  public Order getOrder(UUID orderId, Caller caller) {
    return orderRepository
      .findById(orderId)
      .filter(order -> caller.isAdmin() || order.isPlacedBy(caller.accountId()))
      .orElseThrow(() -> new OrderNotFoundException(orderId));
  }

  private Order loadOrder(UUID orderId) {
    return orderRepository.findById(orderId).orElseThrow(() -> new OrderNotFoundException(orderId));
  }
}
