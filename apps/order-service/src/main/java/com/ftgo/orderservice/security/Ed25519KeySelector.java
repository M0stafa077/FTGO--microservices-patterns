package com.ftgo.orderservice.security;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.KeySourceException;
import com.nimbusds.jose.jwk.Curve;
import com.nimbusds.jose.jwk.JWK;
import com.nimbusds.jose.jwk.JWKMatcher;
import com.nimbusds.jose.jwk.JWKSelector;
import com.nimbusds.jose.jwk.KeyType;
import com.nimbusds.jose.jwk.KeyUse;
import com.nimbusds.jose.jwk.OctetKeyPair;
import com.nimbusds.jose.jwk.source.JWKSource;
import com.nimbusds.jose.jwk.source.RateLimitReachedException;
import com.nimbusds.jose.proc.JWSKeySelector;
import com.nimbusds.jose.proc.SecurityContext;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.PublicKey;
import java.security.spec.X509EncodedKeySpec;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;

@RequiredArgsConstructor
class Ed25519KeySelector implements JWSKeySelector<SecurityContext> {

  private static final byte[] X509_PREFIX = {
    0x30, 0x2a, 0x30, 0x05, 0x06, 0x03, 0x2b, 0x65, 0x70, 0x03, 0x21, 0x00
  };

  private final JWKSource<SecurityContext> keySource;
  private final AtomicBoolean hasLoadedKeys = new AtomicBoolean();

  @Override
  public List<PublicKey> selectJWSKeys(JWSHeader header, @Nullable SecurityContext context)
      throws KeySourceException {
    if (!JWSAlgorithm.EdDSA.equals(header.getAlgorithm())) {
      return List.of();
    }
    List<PublicKey> keys = new ArrayList<>();
    for (JWK key : matchingKeys(header, context)) {
      keys.add(publicKeyOf((OctetKeyPair) key));
    }
    return keys;
  }

  private List<JWK> matchingKeys(JWSHeader header, @Nullable SecurityContext context)
      throws KeySourceException {
    try {
      List<JWK> keys = keySource.get(new JWKSelector(matcherFor(header)), context);
      hasLoadedKeys.set(true);
      return keys;
    } catch (RateLimitReachedException refreshTooSoon) {
      if (hasLoadedKeys.get()) {
        return List.of();
      }
      throw refreshTooSoon;
    }
  }

  private static JWKMatcher matcherFor(JWSHeader header) {
    JWKMatcher.Builder matcher =
        new JWKMatcher.Builder()
            .keyType(KeyType.OKP)
            .curve(Curve.Ed25519)
            .keyUses(KeyUse.SIGNATURE, null);
    String keyId = header.getKeyID();
    if (keyId != null) {
      matcher.keyID(keyId);
    }
    return matcher.build();
  }

  private static PublicKey publicKeyOf(OctetKeyPair key) throws KeySourceException {
    byte[] raw = key.getDecodedX();
    byte[] encoded = new byte[X509_PREFIX.length + raw.length];
    System.arraycopy(X509_PREFIX, 0, encoded, 0, X509_PREFIX.length);
    System.arraycopy(raw, 0, encoded, X509_PREFIX.length, raw.length);
    try {
      return KeyFactory.getInstance("Ed25519").generatePublic(new X509EncodedKeySpec(encoded));
    } catch (GeneralSecurityException invalidKey) {
      throw new KeySourceException("The JWKS has an invalid Ed25519 key", invalidKey);
    }
  }
}
