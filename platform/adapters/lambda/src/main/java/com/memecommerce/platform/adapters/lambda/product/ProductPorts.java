package com.memecommerce.platform.adapters.lambda.product;

import com.memecommerce.product.infra.factory.ProductServiceFactory;
import com.memecommerce.product.port.service.InventoryServiceV1;
import com.memecommerce.product.port.service.ProductServiceV1;

public final class ProductPorts {
  private static final ProductServiceV1 PRODUCT_SERVICE = create();
  private static final InventoryServiceV1 INVENTORY_SERVICE = createInventoryService();
  private ProductPorts(){}
  private static ProductServiceV1 create() {
    // 여기서만 infra 의존
    return ProductServiceFactory.fromEnv();
  }

  private static InventoryServiceV1 createInventoryService() {
    // 여기서만 infra 의존
    return ProductServiceFactory.inventoryFromEnv();
  }

  public static ProductServiceV1 productService() {
    return PRODUCT_SERVICE;
  }
  public static InventoryServiceV1 inventoryService() {
    return INVENTORY_SERVICE;
  }
}
