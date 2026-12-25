package com.ftgo.orderservice.order;

import com.ftgo.orderservice.order.entities.DeliveryInformation;
import com.ftgo.orderservice.order.entities.Order;
import com.ftgo.orderservice.order.exceptions.OrderChangedConcurrentlyException;
import com.ftgo.orderservice.order.exceptions.OrderNotFoundException;
import com.ftgo.orderservice.order.exceptions.UnknownRestaurantException;
import com.ftgo.orderservice.restaurant.Restaurant;
import com.ftgo.orderservice.restaurant.RestaurantService;
import com.ftgo.platform.exception.RuleViolationException;
import com.ftgo.platform.security.Caller;
import java.time.Clock;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.dao.OptimisticLockingFailureException;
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
  public void rejectOrder(UUID orderId, @Nullable RejectionReason reason) {
    Order order = loadOrder(orderId);
    order.reject(reason, clock.instant());
    orderRepository.save(order);
  }

  @Transactional
  public Order cancelOrder(UUID orderId, Caller caller) {
    Order order = visibleOrder(orderId, caller);
    order.cancel(clock.instant());
    return saveRequestedChange(order);
  }

  @Transactional
  public Order reviseOrder(UUID orderId, Caller caller, List<RequestedLineItem> revisions) {
    Order order = visibleOrder(orderId, caller);
    order.revise(revisions, clock.instant());
    return saveRequestedChange(order);
  }

  @Transactional(propagation = Propagation.MANDATORY, noRollbackFor = RuleViolationException.class)
  public void undoCancel(UUID orderId) {
    Order order = loadOrder(orderId);
    order.undoCancel(clock.instant());
    orderRepository.save(order);
  }

  @Transactional(propagation = Propagation.MANDATORY, noRollbackFor = RuleViolationException.class)
  public void confirmCancel(UUID orderId) {
    Order order = loadOrder(orderId);
    order.confirmCancel(clock.instant());
    orderRepository.save(order);
  }

  @Transactional(propagation = Propagation.MANDATORY, noRollbackFor = RuleViolationException.class)
  public void undoRevision(UUID orderId) {
    Order order = loadOrder(orderId);
    order.undoRevision(clock.instant());
    orderRepository.save(order);
  }

  @Transactional(propagation = Propagation.MANDATORY, noRollbackFor = RuleViolationException.class)
  public void confirmRevision(UUID orderId, List<RequestedLineItem> revisions) {
    Order order = loadOrder(orderId);
    order.confirmRevision(revisions, clock.instant());
    orderRepository.save(order);
  }

  @Transactional(readOnly = true)
  public Order getOrder(UUID orderId, Caller caller) {
    return visibleOrder(orderId, caller);
  }

  private Order visibleOrder(UUID orderId, Caller caller) {
    return orderRepository
      .findById(orderId)
      .filter(order -> caller.isAdmin() || order.isPlacedBy(caller.accountId()))
      .orElseThrow(() -> new OrderNotFoundException(orderId));
  }

  private Order saveRequestedChange(Order order) {
    try {
      return orderRepository.saveAndFlush(order);
    } catch (OptimisticLockingFailureException exception) {
      throw new OrderChangedConcurrentlyException(order.getId(), exception);
    }
  }

  private Order loadOrder(UUID orderId) {
    return orderRepository.findById(orderId).orElseThrow(() -> new OrderNotFoundException(orderId));
  }
}
