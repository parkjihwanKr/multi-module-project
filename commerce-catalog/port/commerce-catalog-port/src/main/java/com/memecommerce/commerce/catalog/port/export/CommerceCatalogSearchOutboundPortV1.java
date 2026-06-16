package com.memecommerce.commerce.catalog.port.export;

import com.memecommerce.commerce.catalog.port.usecase.command.SearchCatalogsCommand;
import com.memecommerce.commerce.catalog.port.usecase.result.SearchCatalogResult;
import com.memecommerce.common.pagination.PageResult;

public interface CommerceCatalogSearchOutboundPortV1 {
  PageResult<SearchCatalogResult> search(SearchCatalogsCommand command);
}
