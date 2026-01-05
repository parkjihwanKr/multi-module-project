package com.memecommerce.platform.adapters.lambda.product;

import com.memecommerce.product.infra.factory.ProductServiceFactory;
import com.memecommerce.product.port.service.ProductServiceV1;

public final class ProductPorts {
  private static final ProductServiceV1 PRODUCT_SERVICE = create();
  private ProductPorts(){}
  private static ProductServiceV1 create() {
    // 여기서만 infra 의존
    return ProductServiceFactory.fromEnv();
  }

  public static ProductServiceV1 productService() {
    return PRODUCT_SERVICE;
  }
}
