package com.memecommerce.platform.adapters.core.time;

import java.time.Clock;

public final class PlatformClocks {
  private static final Clock UTC = Clock.systemUTC();

  private PlatformClocks() {}

  public static Clock utc() {
    return UTC;
  }
}
