package com.memecommerce.commerce.catalog.infra.search.service;

import com.memecommerce.commerce.catalog.infra.search.repository.OpenSearchCatalogSearchRepositoryImplV1;
import com.memecommerce.commerce.catalog.port.search.service.CommerceCatalogSearchServiceV1;
import com.memecommerce.commerce.catalog.port.search.usecase.command.SearchCatalogsCommand;
import com.memecommerce.commerce.catalog.port.search.usecase.response.SearchCatalogsResponse;
import com.memecommerce.commerce.catalog.port.search.usecase.result.SearchCatalogResult;
import com.memecommerce.common.pagination.PageResult;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class AlgoliaCommerceCatalogSearchServiceImplV1
    implements CommerceCatalogSearchServiceV1 {
  private final OpenSearchCatalogSearchRepositoryImplV1 searchRepository;

  // alogliaRepository는 테스트를 위해 만들어 놓은 것임으로, dev-prod 환경에서는 openSearch를 이용해 테스트함.
  @Override
  public PageResult<SearchCatalogsResponse> search(SearchCatalogsCommand command){
    PageResult<SearchCatalogResult> searchResult = searchRepository.search(command);
    return searchResult.mapItems(SearchCatalogsResponse::from);
  }
}
