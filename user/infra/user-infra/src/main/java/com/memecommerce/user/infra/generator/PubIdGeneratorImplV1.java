package com.memecommerce.user.infra.generator;

import com.memecommerce.user.port.generator.PubIdGenerator;
import java.security.SecureRandom;
import java.util.Base64;

// S3 인프라 안에서의 bucket Key 역할
public final class PubIdGeneratorImplV1 implements PubIdGenerator {
  private final SecureRandom random = new SecureRandom();
  private static final Base64.Encoder B64 = Base64.getUrlEncoder().withoutPadding();
  @Override
  public String generate() {
    byte[] buf = new byte[10];
    random.nextBytes(buf);
    return "ns-" + B64.encodeToString(buf);
  }
}
