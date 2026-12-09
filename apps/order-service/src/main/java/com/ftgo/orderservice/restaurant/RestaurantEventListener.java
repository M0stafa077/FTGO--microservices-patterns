package com.ftgo.orderservice.restaurant;

import com.ftgo.orderservice.messaging.MessageDispatcher;
import com.ftgo.orderservice.messaging.MessageHandler;
import com.ftgo.orderservice.money.Money;
import com.ftgo.orderservice.restaurant.event.RestaurantCreated;
import com.ftgo.orderservice.restaurant.event.RestaurantMenu;
import com.ftgo.orderservice.restaurant.event.RestaurantMenuRevised;
import java.util.List;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
class RestaurantEventListener {

  private static final String TOPIC = "restaurant.events";

  private final MessageDispatcher dispatcher;
  private final List<MessageHandler<?>> handlers;

  RestaurantEventListener(MessageDispatcher dispatcher, RestaurantService restaurantService) {
    this.dispatcher = dispatcher;
    this.handlers = List.of(
      new MessageHandler<>("RestaurantCreated", RestaurantCreated.class, event ->
        restaurantService.addRestaurant(
          event.restaurantId(),
          event.name(),
          menuItemsOf(event.menu())
        )
      ),
      new MessageHandler<>("RestaurantMenuRevised", RestaurantMenuRevised.class, event ->
        restaurantService.reviseMenu(event.restaurantId(), menuItemsOf(event.menu()))
      )
    );
  }

  @KafkaListener(topics = TOPIC)
  public void receive(ConsumerRecord<String, String> record) {
    dispatcher.dispatch(record, handlers);
  }

  private static List<MenuItem> menuItemsOf(RestaurantMenu menu) {
    return menu
      .items()
      .stream()
      .map(item ->
        MenuItem.of(
          item.id(),
          item.name(),
          Money.of(item.price().amount(), item.price().currency())
        )
      )
      .toList();
  }
}
