package com.memecommerce.product.port.export;

import com.memecommerce.product.port.snapshot.ProductSnapshot;

public interface ProductCommandOutboundPortV1 {
  ProductSnapshot updateSoldOut(String productId);
}
