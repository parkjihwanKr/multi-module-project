package com.memecommerce.product.port.service;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.port.usecase.query.GetProductSummaryPageQuery;
import com.memecommerce.product.port.usecase.result.GetProductSummaryResult;

public interface ProductQueryServiceV1 {
  void assertNameNotDuplicated(String name);
  Product getById(String id);
  PageResult<GetProductSummaryResult> getSummaryPage(
      GetProductSummaryPageQuery query);
  Product existAndValidById(String productId, String ownerSub);
}
