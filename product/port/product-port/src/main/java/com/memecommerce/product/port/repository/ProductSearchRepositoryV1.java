package com.memecommerce.product.port.repository;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.product.port.usecase.command.SearchProductsCommand;
import com.memecommerce.product.port.usecase.result.SearchProductResult;

public interface ProductSearchRepositoryV1 {
  PageResult<SearchProductResult> search(SearchProductsCommand command);
}
