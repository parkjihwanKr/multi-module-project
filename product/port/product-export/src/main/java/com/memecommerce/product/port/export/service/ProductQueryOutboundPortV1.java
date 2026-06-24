package com.memecommerce.product.port.export.service;


import com.memecommerce.product.port.export.snapshot.ProductSalesSnapshot;
import com.memecommerce.product.port.export.snapshot.ProductSnapshot;

public interface ProductQueryOutboundPortV1 {
  ProductSnapshot findOnSaleSnapshotById(String id);
  ProductSalesSnapshot getOnSalesSnapshot(String id);
  ProductSnapshot getSnapshotById(String id);
  int getMyProductTotalCount(String sub);
}
