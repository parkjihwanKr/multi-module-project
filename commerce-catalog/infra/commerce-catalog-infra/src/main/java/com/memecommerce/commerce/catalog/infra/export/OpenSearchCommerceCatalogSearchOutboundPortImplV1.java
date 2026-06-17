package com.memecommerce.commerce.catalog.infra.export;

import com.memecommerce.commerce.catalog.port.export.CommerceCatalogSearchOutboundPortV1;
import com.memecommerce.commerce.catalog.port.repository.CommerceCatalogSearchRepositoryV1;
import com.memecommerce.commerce.catalog.port.usecase.command.SearchCatalogsCommand;
import com.memecommerce.commerce.catalog.port.usecase.result.SearchCatalogResult;
import com.memecommerce.common.pagination.PageResult;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class OpenSearchCommerceCatalogSearchOutboundPortImplV1
    implements CommerceCatalogSearchOutboundPortV1 {

  private final CommerceCatalogSearchRepositoryV1 searchRepository;

  @Override
  public PageResult<SearchCatalogResult> search(SearchCatalogsCommand command){
    return searchRepository.search(command);
  }
}