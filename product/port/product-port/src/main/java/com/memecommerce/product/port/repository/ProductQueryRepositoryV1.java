package com.memecommerce.product.port.repository;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.port.usecase.query.GetProductSummaryPageQuery;
import com.memecommerce.product.port.usecase.result.GetProductSummaryResult;
import java.util.Optional;

public interface ProductQueryRepositoryV1 {
  Optional<Product> findById(String productId);
  void assertNameNotDuplicated(String name);
  PageResult<GetProductSummaryResult> getSummaryPage(GetProductSummaryPageQuery query);
  int getMyProductTotalCount(String sub);
}
