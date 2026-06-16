package com.memecommerce.commerce.catalog.port.repository;

import com.memecommerce.commerce.catalog.port.usecase.command.SearchCatalogsCommand;
import com.memecommerce.commerce.catalog.port.usecase.result.SearchCatalogResult;
import com.memecommerce.common.pagination.PageResult;

public interface CommerceCatalogSearchRepositoryV1 {
  PageResult<SearchCatalogResult> search(SearchCatalogsCommand command);
}
