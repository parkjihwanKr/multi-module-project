package com.memecommerce.commerce.catalog.port.search.service;

import com.memecommerce.commerce.catalog.port.search.usecase.request.SearchCatalogsRequest;
import com.memecommerce.common.pagination.PageResult;

// 벡터 검색 페이지는 후보 카탈로그 ID와 공급자의 다음 조회 토큰을 전달한다.
public interface CommerceCatalogVectorSearchServiceV1 {
  PageResult<String> search(SearchCatalogsRequest request);
}
