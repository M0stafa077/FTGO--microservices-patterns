package com.ftgo.orderservice.order.dtos;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.ftgo.orderservice.order.RejectionReason;
import com.ftgo.orderservice.order.entities.Order;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

public record OrderResponse(
  UUID id,
  String state,
  @JsonInclude(JsonInclude.Include.NON_NULL) @Nullable RejectionReason rejectionReason,
  UUID consumerId,
  UUID restaurantId,
  String restaurantName,
  List<LineItemResponse> lineItems,
  MoneyResponse orderTotal,
  AddressResponse deliveryAddress,
  @JsonFormat(pattern = OrderResponse.TIMESTAMP_PATTERN, timezone = "UTC") Instant deliveryTime,
  @JsonFormat(pattern = OrderResponse.TIMESTAMP_PATTERN, timezone = "UTC") Instant createdAt
) {
  static final String TIMESTAMP_PATTERN = "uuuu-MM-dd'T'HH:mm:ss.SSS'Z'";

  public static OrderResponse of(Order order) {
    return new OrderResponse(
      order.getId(),
      order.getState().name(),
      order.getRejectionReason(),
      order.getConsumerId(),
      order.getRestaurantId(),
      order.getRestaurantName(),
      order.getLineItems().stream().map(LineItemResponse::of).toList(),
      MoneyResponse.of(order.total()),
      AddressResponse.of(order.getDeliveryInformation().getAddress()),
      order.getDeliveryInformation().getTime(),
      order.getCreatedAt()
    );
  }
}
