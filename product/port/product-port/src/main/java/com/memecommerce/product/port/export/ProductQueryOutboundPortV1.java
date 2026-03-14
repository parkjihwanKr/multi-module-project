package com.memecommerce.product.port.export;

import com.memecommerce.product.port.snapshot.ProductSnapshot;

public interface ProductQueryOutboundPortV1 {
  ProductSnapshot updateSoldOut(String productId);
  ProductSnapshot findOnSaleSnapshotById(String productId);
}
