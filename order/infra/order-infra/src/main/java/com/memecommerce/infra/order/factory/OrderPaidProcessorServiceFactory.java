package com.memecommerce.infra.order.factory;

import com.memecommerce.infra.order.service.OrderPaidProcessorServiceImplV1;
import com.memecommerce.order.domain.service.OrderPaidProcessorServiceV1;

public final class OrderPaidProcessorServiceFactory {

  private static volatile OrderPaidProcessorServiceV1 SINGLETON;

  private OrderPaidProcessorServiceFactory() {
  }

  public static OrderPaidProcessorServiceV1 fromEnv() {
    if (SINGLETON == null) {
      synchronized (OrderPaidProcessorServiceFactory.class) {
        if (SINGLETON == null) {
          SINGLETON = build();
        }
      }
    }
    return SINGLETON;
  }

  private static OrderPaidProcessorServiceV1 build() {
    // DynamoDbEnhancedClient enhanced = defaultEnhanced();
    // ProductStockRepository stockRepo = new ProductStockRepositoryImplV1(enhanced, ...);
    // InventoryService inventoryService = new InventoryServiceImplV1(stockRepo, ...);

    // return new OrderPaidProcessorServiceImplV1(inventoryService, ...);

    return new OrderPaidProcessorServiceImplV1();
  }
}
