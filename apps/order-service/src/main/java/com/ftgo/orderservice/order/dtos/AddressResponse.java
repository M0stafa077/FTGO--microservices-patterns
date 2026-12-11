package com.ftgo.orderservice.order.dtos;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.ftgo.orderservice.order.entities.Address;
import org.jspecify.annotations.Nullable;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record AddressResponse(
  String street1,
  @Nullable String street2,
  String city,
  String state,
  String zip
) {
  public static AddressResponse of(Address address) {
    return new AddressResponse(
      address.getStreet1(),
      address.getStreet2(),
      address.getCity(),
      address.getState(),
      address.getZip()
    );
  }
}
