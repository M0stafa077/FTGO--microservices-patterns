package com.ftgo.orderservice.security;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.JWSVerifier;
import com.nimbusds.jose.jca.JCAContext;
import com.nimbusds.jose.util.Base64URL;
import java.security.GeneralSecurityException;
import java.security.PublicKey;
import java.security.Signature;
import java.security.SignatureException;
import java.util.Set;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
class Ed25519SignatureVerifier implements JWSVerifier {

  private final PublicKey key;
  private final JCAContext jcaContext = new JCAContext();

  @Override
  public boolean verify(
    JWSHeader header,
    byte[] signingInput,
    Base64URL signature
  ) throws JOSEException {
    try {
      Signature verifier = Signature.getInstance("Ed25519");
      verifier.initVerify(key);
      verifier.update(signingInput);
      return verifier.verify(signature.decode());
    } catch (SignatureException malformedSignature) {
      return false;
    } catch (GeneralSecurityException failure) {
      throw new JOSEException("Ed25519 signature check failed", failure);
    }
  }

  @Override
  public Set<JWSAlgorithm> supportedJWSAlgorithms() {
    return Set.of(JWSAlgorithm.EdDSA);
  }

  @Override
  public JCAContext getJCAContext() {
    return jcaContext;
  }
}
