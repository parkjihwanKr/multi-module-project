package com.memecommerce.commerce.catalog.port.search.service;

import com.memecommerce.commerce.catalog.port.search.usecase.query.GetCommerceCatalogNamePageQuery;
import com.memecommerce.common.pagination.PageResult;

public interface CommerceCatalogNameSearchServiceV1 {
  // 정규화된 전체 이름의 해시를 기준으로 카탈로그 ID만 읽는다.
  PageResult<String> getExactNamePage(GetCommerceCatalogNamePageQuery query);
  // 유형·판매 상태 파티션에서 부분 이름 비교에 필요한 이름과 ID를 읽는다.
  PageResult<TitleCandidate> getPublicTitlePage(String sourceStatus, String cursor, int limit);
  record TitleCandidate(String catalogId, String title) {}
}
