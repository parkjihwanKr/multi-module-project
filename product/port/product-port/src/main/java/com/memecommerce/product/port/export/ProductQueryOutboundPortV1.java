package com.memecommerce.product.port.export;

import com.memecommerce.product.port.snapshot.ProductSalesSnapshot;
import com.memecommerce.product.port.snapshot.ProductSnapshot;
import java.util.List;

public interface ProductQueryOutboundPortV1 {
  ProductSnapshot findOnSaleSnapshotById(String id);
  ProductSalesSnapshot getOnSalesSnapshot(String id);
  ProductSnapshot getSnapshotById(String id);
  List<ProductSnapshot> getSnapshotsByUpdatedAtIndex();
}
