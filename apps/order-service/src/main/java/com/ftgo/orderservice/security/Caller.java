package com.ftgo.orderservice.security;

import java.util.UUID;
import org.springframework.security.oauth2.jwt.Jwt;

public record Caller(UUID accountId, Role role) {
  public static Caller of(Jwt token) {
    String subject = token.getSubject();
    String role = token.getClaimAsString(AccessTokenClaimsValidator.ROLE_CLAIM);
    if (subject == null || role == null) {
      throw new IllegalStateException("A validated access token has a sub and a role claim");
    }
    return new Caller(UUID.fromString(subject), Role.valueOf(role));
  }

  public boolean isAdmin() {
    return role == Role.ADMIN;
  }
}
