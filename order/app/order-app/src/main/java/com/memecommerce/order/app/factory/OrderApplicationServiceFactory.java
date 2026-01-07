package com.memecommerce.order.app.factory;

import com.memecommerce.order.app.policy.OrderPolicies;
import com.memecommerce.order.app.service.OrderApplicationServiceImplV2;
import com.memecommerce.order.app.service.OrderApplicationServiceV2;
import com.memecommerce.order.port.repository.OrderTxnRepositoryV1;
import com.memecommerce.order.port.service.OrderServiceV1;
import com.memecommerce.product.port.service.ProductServiceV1;
import com.memecommerce.user.port.service.UserServiceV1;

public final class OrderApplicationServiceFactory {

  private static volatile OrderApplicationServiceV2 SINGLETON;

  private OrderApplicationServiceFactory() {}

  public static OrderApplicationServiceV2 create(
      OrderPolicies policies, OrderServiceV1 orderService,
      UserServiceV1 userService, ProductServiceV1 productService,
      OrderTxnRepositoryV1 orderTxnRepository) {
    OrderApplicationServiceV2 local = SINGLETON;
    if (local == null) {
      synchronized (OrderApplicationServiceFactory.class) {
        local = SINGLETON;
        if (local == null) {
          local = new OrderApplicationServiceImplV2(
              policies, orderService, userService, productService, orderTxnRepository);
          SINGLETON = local;
        }
      }
    }
    return local;
  }
}
