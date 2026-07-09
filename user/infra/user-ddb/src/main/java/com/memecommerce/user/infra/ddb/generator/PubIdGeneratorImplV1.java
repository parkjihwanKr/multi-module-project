package com.memecommerce.user.infra.ddb.generator;

import java.security.SecureRandom;
import java.util.Base64;

// S3 인프라 안에서의 버킷 키 역할
public final class PubIdGeneratorImplV1 {
  private final SecureRandom random = new SecureRandom();
  private static final Base64.Encoder B64 = Base64.getUrlEncoder().withoutPadding();

  public String generate() {
    byte[] buf = new byte[10];
    random.nextBytes(buf);
    return "ns-" + B64.encodeToString(buf);
  }
}
