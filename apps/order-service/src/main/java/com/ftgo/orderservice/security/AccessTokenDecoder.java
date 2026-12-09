package com.ftgo.orderservice.security;

import com.ftgo.orderservice.config.AccessTokenSettings;
import com.nimbusds.jose.JOSEObjectType;
import com.nimbusds.jose.jwk.source.JWKSource;
import com.nimbusds.jose.jwk.source.JWKSourceBuilder;
import com.nimbusds.jose.proc.DefaultJOSEObjectTypeVerifier;
import com.nimbusds.jose.proc.SecurityContext;
import com.nimbusds.jose.util.DefaultResourceRetriever;
import com.nimbusds.jwt.proc.DefaultJWTProcessor;
import java.net.MalformedURLException;
import java.net.URI;
import java.net.URL;
import java.time.Duration;
import java.util.List;
import org.jspecify.annotations.Nullable;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimNames;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtIssuerValidator;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.stereotype.Component;

@Component
class AccessTokenDecoder implements JwtDecoder {

  private static final JOSEObjectType ACCESS_TOKEN_TYPE = new JOSEObjectType("at+jwt");
  private static final int JWKS_TIMEOUT_MILLIS = 2_000;
  private static final Duration CLOCK_SKEW = Duration.ofSeconds(5);

  private final NimbusJwtDecoder delegate;

  AccessTokenDecoder(AccessTokenSettings settings) {
    DefaultJWTProcessor<SecurityContext> processor = new DefaultJWTProcessor<>();
    processor.setJWSTypeVerifier(new DefaultJOSEObjectTypeVerifier<>(ACCESS_TOKEN_TYPE));
    processor.setJWSKeySelector(new Ed25519KeySelector(keySourceOf(settings)));
    processor.setJWSVerifierFactory(new Ed25519VerifierFactory());
    processor.setJWTClaimsSetVerifier((claims, context) -> {});
    this.delegate = new NimbusJwtDecoder(processor);
    this.delegate.setJwtValidator(
        new DelegatingOAuth2TokenValidator<>(
            new JwtTimestampValidator(CLOCK_SKEW),
            new JwtIssuerValidator(settings.issuer()),
            new JwtClaimValidator<@Nullable List<String>>(
                JwtClaimNames.AUD,
                audience -> audience != null && audience.contains(settings.audience())),
            new AccessTokenClaimsValidator()));
  }

  @Override
  public Jwt decode(String token) {
    return delegate.decode(token);
  }

  private static JWKSource<SecurityContext> keySourceOf(AccessTokenSettings settings) {
    try {
      URL jwksUrl = URI.create(settings.jwksUrl()).toURL();
      return JWKSourceBuilder.create(
              jwksUrl, new DefaultResourceRetriever(JWKS_TIMEOUT_MILLIS, JWKS_TIMEOUT_MILLIS))
          .build();
    } catch (MalformedURLException invalidUrl) {
      throw new IllegalArgumentException("ftgo.access-token.jwks-url is not a URL", invalidUrl);
    }
  }
}
