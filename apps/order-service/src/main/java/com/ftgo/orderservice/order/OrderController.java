package com.ftgo.orderservice.order;

import com.ftgo.orderservice.order.dtos.AddressRequest;
import com.ftgo.orderservice.order.dtos.LineItemRequest;
import com.ftgo.orderservice.order.dtos.OrderResponse;
import com.ftgo.orderservice.order.dtos.PlaceOrderRequest;
import com.ftgo.orderservice.order.dtos.ReviseOrderRequest;
import com.ftgo.orderservice.order.entities.Address;
import com.ftgo.orderservice.order.entities.DeliveryInformation;
import com.ftgo.orderservice.order.entities.Order;
import com.ftgo.orderservice.security.Caller;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/orders")
@RequiredArgsConstructor
class OrderController {

  private final OrderService orderService;

  @PostMapping
  ResponseEntity<OrderResponse> placeOrder(
    @AuthenticationPrincipal Jwt token,
    @Valid @RequestBody PlaceOrderRequest request
  ) {
    Order order = orderService.placeOrder(
      Caller.of(token).accountId(),
      UUID.fromString(request.restaurantId()),
      requestedLineItemsOf(request.lineItems()),
      DeliveryInformation.of(
        addressOf(request.deliveryAddress()),
        request.deliveryTime().toInstant()
      )
    );
    return ResponseEntity.created(URI.create("/orders/" + order.getId())).body(
      OrderResponse.of(order)
    );
  }

  @GetMapping("/{orderId}")
  OrderResponse getOrder(@AuthenticationPrincipal Jwt token, @PathVariable UUID orderId) {
    return OrderResponse.of(orderService.getOrder(orderId, Caller.of(token)));
  }

  @PostMapping("/{orderId}/cancel")
  OrderResponse cancelOrder(@AuthenticationPrincipal Jwt token, @PathVariable UUID orderId) {
    return OrderResponse.of(orderService.cancelOrder(orderId, Caller.of(token)));
  }

  @PostMapping("/{orderId}/revise")
  OrderResponse reviseOrder(
    @AuthenticationPrincipal Jwt token,
    @PathVariable UUID orderId,
    @Valid @RequestBody ReviseOrderRequest request
  ) {
    return OrderResponse.of(
      orderService.reviseOrder(orderId, Caller.of(token), requestedLineItemsOf(request.lineItems()))
    );
  }

  private static Address addressOf(AddressRequest address) {
    return Address.of(
      address.street1(),
      address.street2(),
      address.city(),
      address.state(),
      address.zip()
    );
  }

  private static List<RequestedLineItem> requestedLineItemsOf(List<LineItemRequest> lineItems) {
    return lineItems
      .stream()
      .map(item -> new RequestedLineItem(item.menuItemId(), item.quantity()))
      .toList();
  }
}
