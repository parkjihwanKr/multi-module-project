package com.memecommerce.commerce.catalog.port.repository;

import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalog;
import com.memecommerce.commerce.catalog.port.usecase.query.GetCommerceCatalogSummaryQuery;
import com.memecommerce.common.pagination.PageResult;
import java.util.Optional;

public interface CommerceCatalogQueryRepositoryV1 {
  PageResult<CommerceCatalog> getSummaryPage(GetCommerceCatalogSummaryQuery query);
  Optional<CommerceCatalog> findById(String id);
  boolean checkDuplicateName(String name);
}
