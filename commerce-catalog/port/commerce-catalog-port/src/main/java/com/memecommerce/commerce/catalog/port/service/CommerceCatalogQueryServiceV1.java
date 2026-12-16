package com.memecommerce.commerce.catalog.port.service;

import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalog;
import com.memecommerce.commerce.catalog.port.usecase.query.GetCommerceCatalogSummaryQuery;
import com.memecommerce.common.pagination.PageResult;

public interface CommerceCatalogQueryServiceV1 {
  PageResult<CommerceCatalog> getSummaryPage(GetCommerceCatalogSummaryQuery query);
  CommerceCatalog getById(String id);
  boolean checkDuplicateName(String name);
}
