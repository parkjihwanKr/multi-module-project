package com.memecommerce.product.contract.app;

import com.memecommerce.product.contract.event.ProductSaleScheduleMessage;

public interface ProductSaleScheduleApplicationServiceV1 {
  void consume(ProductSaleScheduleMessage message);
}
