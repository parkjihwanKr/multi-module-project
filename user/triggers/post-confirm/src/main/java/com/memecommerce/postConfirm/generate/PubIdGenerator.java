package com.memecommerce.postConfirm.generate;

import java.security.SecureRandom;
import java.util.Base64;

public interface PubIdGenerator {
  String generate();

  public final class RandomPubIdGenerator implements PubIdGenerator {
    private final SecureRandom random = new SecureRandom();
    private static final Base64.Encoder B64 = Base64.getUrlEncoder().withoutPadding();
    @Override
    public String generate() {
      byte[] buf = new byte[10];
      random.nextBytes(buf);
      return "ns-" + B64.encodeToString(buf);
    }
  }
}
