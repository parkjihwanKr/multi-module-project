package com.memecommerce.commerce.catalog.infra.search.service;

import com.memecommerce.commerce.catalog.domain.exception.CommerceCatalogCustomException;
import com.memecommerce.commerce.catalog.domain.exception.CommerceCatalogExceptionCode;
import com.memecommerce.commerce.catalog.infra.search.repository.CommerceCatalogNameQueryDdbAdapterV1;
import com.memecommerce.commerce.catalog.port.search.service.CommerceCatalogNameSearchServiceV1;
import com.memecommerce.commerce.catalog.port.search.usecase.query.GetCommerceCatalogNamePageQuery;
import com.memecommerce.common.pagination.PageResult;
import java.util.Objects;

public final class CommerceCatalogNameSearchServiceImplV1
    implements CommerceCatalogNameSearchServiceV1 {

  private final CommerceCatalogNameQueryDdbAdapterV1 adapter;

  public CommerceCatalogNameSearchServiceImplV1(CommerceCatalogNameQueryDdbAdapterV1 adapter) {
    this.adapter = Objects.requireNonNull(adapter);
  }

  @Override
  public PageResult<TitleCandidate> getPublicTitlePage(String sourceStatus, String cursor, int limit) {
    try {
      // DynamoDB 조회를 위임하고 실패는 상품 검색 오류로 변환한다.
      return adapter.getPublicTitlePage(sourceStatus, cursor, limit);
    } catch (RuntimeException exception) {
      throw new CommerceCatalogCustomException(
          CommerceCatalogExceptionCode.SEARCH_FAILED, "상품명 후보를 읽지 못했습니다. 잠시 후 다시 시도해 주세요.");
    }
  }

  @Override
  public PageResult<String> getExactNamePage(GetCommerceCatalogNamePageQuery query) {
    try {
      // 해시 기반 정확 일치 조회도 같은 검색 오류 계약을 사용한다.
      return adapter.getExactNamePage(query);
    } catch (RuntimeException exception) {
      throw new CommerceCatalogCustomException(
          CommerceCatalogExceptionCode.SEARCH_FAILED, "상품명 검색을 처리하지 못했습니다. 잠시 후 다시 시도해 주세요.");
    }
  }
}
