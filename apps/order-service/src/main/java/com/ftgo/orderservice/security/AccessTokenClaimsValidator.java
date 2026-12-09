package com.ftgo.orderservice.security;

import java.util.regex.Pattern;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2ErrorCodes;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;

class AccessTokenClaimsValidator implements OAuth2TokenValidator<Jwt> {

  static final String ROLE_CLAIM = "role";
  private static final Pattern UUID_FORMAT = Pattern.compile(
    "[0-9a-f]{8}-[0-9a-f]{4}-[1-8][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}"
  );

  @Override
  public OAuth2TokenValidatorResult validate(Jwt token) {
    String subject = token.getSubject();
    if (subject == null || !UUID_FORMAT.matcher(subject).matches()) {
      return failure("The sub claim must be a UUID");
    }

    if (token.getIssuedAt() == null || token.getExpiresAt() == null) {
      return failure("The iat and exp claims are required");
    }

    Object role = token.getClaims().get(ROLE_CLAIM);
    if (!(role instanceof String name) || !Role.isKnown(name)) {
      return failure("The role claim is not a known role");
    }

    return OAuth2TokenValidatorResult.success();
  }

  private static OAuth2TokenValidatorResult failure(String description) {
    return OAuth2TokenValidatorResult.failure(
      new OAuth2Error(OAuth2ErrorCodes.INVALID_TOKEN, description, null)
    );
  }
}
