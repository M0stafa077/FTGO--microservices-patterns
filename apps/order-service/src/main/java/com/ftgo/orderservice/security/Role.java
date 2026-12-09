package com.ftgo.orderservice.security;

import java.util.Arrays;

public enum Role {
  CONSUMER,
  ADMIN;

  static boolean isKnown(String claim) {
    return Arrays.stream(values()).anyMatch(role -> role.name().equals(claim));
  }
}
