package com.memecommerce.platform.adapters.lambda.order;

import com.memecommerce.order.infra.factory.OrderPaidProcessorServiceFactory;
import com.memecommerce.order.infra.factory.OrderServiceFactory;
import com.memecommerce.order.port.service.OrderPaidProcessorServiceV1;
import com.memecommerce.order.port.service.OrderServiceV1;

public final class OrderPorts {
  private static final OrderServiceV1 ORDER_SERVICE = create();
  private static final OrderPaidProcessorServiceV1 ORDER_PAID_PROCESSOR_SERVICE = createPaidProcessorService();
  private OrderPorts() {}

  private static OrderServiceV1 create() {
    // 여기서만 infra 의존
    return OrderServiceFactory.fromEnv();
  }

  private static OrderPaidProcessorServiceV1 createPaidProcessorService() {
    // 여기서만 infra 의존
    return OrderPaidProcessorServiceFactory.fromEnv();
  }

  public static OrderServiceV1 orderService() {
    return ORDER_SERVICE;
  }
  public static OrderPaidProcessorServiceV1 orderPaidProcessorService() {
    return ORDER_PAID_PROCESSOR_SERVICE;
  }
}

