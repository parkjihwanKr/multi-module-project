package com.memecommerce.infra.order.factory;

import com.memecommerce.infra.order.service.InventoryPortImplV1;
import com.memecommerce.infra.order.service.OrderPaidProcessorServiceImplV1;
import com.memecommerce.order.domain.port.InventoryPortV1;
import com.memecommerce.order.domain.service.OrderPaidProcessorServiceV1;
import com.memecommerce.product.domain.repository.ProductRepositoryV1;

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
    ProductRepositoryV1 productRepository = null;
    InventoryPortV1 inventoryPort = new InventoryPortImplV1(productRepository);
    return new OrderPaidProcessorServiceImplV1(inventoryPort);
  }
}
