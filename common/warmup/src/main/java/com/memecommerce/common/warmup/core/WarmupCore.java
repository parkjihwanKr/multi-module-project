package com.memecommerce.common.warmup.core;

import java.net.URLDecoder;
import java.net.URLEncoder;
import java.util.Base64;

public final class WarmupCore {
  private WarmupCore() {}
  public static void base() {
    try {
      URLEncoder.encode("w", java.nio.charset.StandardCharsets.UTF_8);
      URLDecoder.decode("w", java.nio.charset.StandardCharsets.UTF_8);
      Base64.getUrlEncoder().withoutPadding().encodeToString(new byte[]{1});
      Base64.getUrlDecoder().decode("dwo=");
    } catch (Exception ignore) {}
  }
}

