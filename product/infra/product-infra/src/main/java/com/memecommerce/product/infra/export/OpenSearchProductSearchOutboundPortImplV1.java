package com.memecommerce.product.infra.export;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.product.port.export.ProductSearchOutboundPortV1;
import com.memecommerce.product.port.repository.ProductSearchRepositoryV1;
import com.memecommerce.product.port.usecase.command.SearchProductsCommand;
import com.memecommerce.product.port.usecase.result.SearchProductResult;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class OpenSearchProductSearchOutboundPortImplV1 implements ProductSearchOutboundPortV1 {

  private final ProductSearchRepositoryV1 searchRepository;

  @Override
  public PageResult<SearchProductResult> search(SearchProductsCommand command) {
    return searchRepository.search(command);
  }
}