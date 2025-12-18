package com.memecommerce.order.infra.factory;

import com.memecommerce.order.infra.service.OrderPaidProcessorServiceImplV1;
import com.memecommerce.order.infra.service.ProductInventoryAdapterImplV1;
import com.memecommerce.order.port.service.OrderPaidProcessorServiceV1;
import com.memecommerce.product.port.repository.ProductRepositoryV1;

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
    ProductInventoryAdapterImplV1 inventoryPort = new ProductInventoryAdapterImplV1(productRepository);
    return new OrderPaidProcessorServiceImplV1(inventoryPort);
  }
}
