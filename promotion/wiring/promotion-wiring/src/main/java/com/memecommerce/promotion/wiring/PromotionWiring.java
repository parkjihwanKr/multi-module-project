package com.memecommerce.promotion.wiring;

import com.memecommerce.promotion.app.PromotionApplicationServiceImplV1;
import com.memecommerce.promotion.port.app.PromotionApplicationServiceV1;

public final class PromotionWiring {
  private PromotionWiring() {}

  public static PromotionApplicationServiceV1 applicationService() {
    return new PromotionApplicationServiceImplV1();
  }
}
