package com.memecommerce.product.port.query.service;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.port.query.usecase.query.GetProductSummaryPageQuery;
import com.memecommerce.product.port.query.usecase.result.GetProductSummaryResult;

public interface ProductQueryServiceV1 {
  void assertNameNotDuplicated(String name);
  Product getById(String id);
  PageResult<GetProductSummaryResult> getSummaryPage(
      GetProductSummaryPageQuery query);
}
