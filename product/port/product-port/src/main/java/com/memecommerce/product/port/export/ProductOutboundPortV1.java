package com.memecommerce.product.port.export;

import com.memecommerce.product.port.snapshot.ProductSnapshot;
import com.memecommerce.product.port.snapshot.ProductThumbnailSnapshot;
import java.util.List;
import java.util.Set;

public interface ProductOutboundPortV1 {
  // 주문/예약 등이 필요로 하는 “읽기” 최소 계약
  ProductSnapshot findOnSaleSnapshotById(String productId);

  // 마이페이지/주문목록 등에서 썸네일이 필요할 때
  ProductThumbnailSnapshot findThumbnailById(String productId);
  List<ProductThumbnailSnapshot> batchFindThumbnailsByIds(Set<String> productIds);
  void assertOwnedBy(String productId, String ownerSub);
}
