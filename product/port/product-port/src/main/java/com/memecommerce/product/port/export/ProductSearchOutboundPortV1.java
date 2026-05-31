package com.memecommerce.product.port.export;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.product.port.usecase.command.SearchProductsCommand;
import com.memecommerce.product.port.usecase.result.SearchProductResult;

public interface ProductSearchOutboundPortV1 {
  PageResult<SearchProductResult> search(SearchProductsCommand command);
}
