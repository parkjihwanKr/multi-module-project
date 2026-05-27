package com.memecommerce.cart.wiring;

import com.memecommerce.cart.app.CartApplicationServiceImplV1;
import com.memecommerce.cart.port.app.CartApplicationServiceV1;

public class CartWiring {
  private CartWiring(){}
  private static volatile CartApplicationServiceV1 cachedCartApplicationService;
  public static CartApplicationServiceV1 applicationService() {
    CartApplicationServiceV1 local = cachedCartApplicationService;
    if (local != null) return local;

    synchronized (CartWiring.class) {
      if (cachedCartApplicationService != null)
        return cachedCartApplicationService;
      cachedCartApplicationService = new CartApplicationServiceImplV1();
      return cachedCartApplicationService;
    }
  }
}
