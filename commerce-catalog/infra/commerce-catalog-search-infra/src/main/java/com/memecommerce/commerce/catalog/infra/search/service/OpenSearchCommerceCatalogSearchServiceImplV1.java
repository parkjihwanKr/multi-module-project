package com.memecommerce.commerce.catalog.infra.search.service;

import com.memecommerce.commerce.catalog.infra.search.repository.OpenSearchCatalogSearchRepositoryImplV1;
import com.memecommerce.commerce.catalog.port.search.service.CommerceCatalogSearchServiceV1;
import com.memecommerce.commerce.catalog.port.search.usecase.command.SearchCatalogsCommand;
import com.memecommerce.commerce.catalog.port.search.usecase.response.SearchCatalogsResponse;
import com.memecommerce.commerce.catalog.port.search.usecase.result.SearchCatalogResult;
import com.memecommerce.common.pagination.PageResult;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class OpenSearchCommerceCatalogSearchServiceImplV1
    implements CommerceCatalogSearchServiceV1 {

  private final OpenSearchCatalogSearchRepositoryImplV1 searchRepository;

  @Override
  public PageResult<SearchCatalogsResponse> search(SearchCatalogsCommand command){
    PageResult<SearchCatalogResult> searchPageResult = searchRepository.search(command);
    return searchPageResult.mapItems(SearchCatalogsResponse::from);
  }
}
