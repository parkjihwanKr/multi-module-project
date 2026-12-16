package com.memecommerce.commerce.catalog.infra.service;

import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalog;
import com.memecommerce.commerce.catalog.domain.exception.CommerceCatalogCustomException;
import com.memecommerce.commerce.catalog.domain.exception.CommerceCatalogExceptionCode;
import com.memecommerce.commerce.catalog.port.usecase.query.GetCommerceCatalogSummaryQuery;
import com.memecommerce.commerce.catalog.port.repository.CommerceCatalogQueryRepositoryV1;
import com.memecommerce.commerce.catalog.port.service.CommerceCatalogQueryServiceV1;
import com.memecommerce.common.pagination.PageResult;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class CommerceCatalogQueryServiceImplV1 implements CommerceCatalogQueryServiceV1 {

  private final CommerceCatalogQueryRepositoryV1 queryRepository;

  @Override
  public PageResult<CommerceCatalog> getSummaryPage(GetCommerceCatalogSummaryQuery query) {
    return queryRepository.getSummaryPage(query);
  }

  @Override
  public CommerceCatalog getById(String id) {
    return queryRepository.findById(id).orElseThrow(
        () -> new CommerceCatalogCustomException(CommerceCatalogExceptionCode.NOT_FOUND));
  }

  @Override
  public boolean checkDuplicateName(String name) {
    return queryRepository.checkDuplicateName(name);
  }
}
