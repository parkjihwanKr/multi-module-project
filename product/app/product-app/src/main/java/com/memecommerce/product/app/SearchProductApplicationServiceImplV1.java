package com.memecommerce.product.app;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.product.domain.exception.ProductCustomException;
import com.memecommerce.product.domain.exception.ProductExceptionCode;
import com.memecommerce.product.port.app.SearchProductApplicationServiceV1;
import com.memecommerce.product.port.export.ProductSearchOutboundPortV1;
import com.memecommerce.product.port.usecase.command.SearchProductsCommand;
import com.memecommerce.product.port.usecase.request.SearchProductsRequest;
import com.memecommerce.product.port.usecase.response.SearchProductsResponse;
import com.memecommerce.product.port.usecase.result.SearchProductResult;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class SearchProductApplicationServiceImplV1 implements SearchProductApplicationServiceV1 {

  private final ProductSearchOutboundPortV1 productSearchOutboundPort;

  @Override
  public PageResult<SearchProductsResponse> search(SearchProductsRequest request) {
    // 1) 검색 요청 검증
    validateObject(request);

    // 2) App 요청 객체를 검색 Command로 변환
    SearchProductsCommand command = SearchProductsCommand.from(request);

    // 3) Wiring 계층에서 결정한 검색 Provider로 상품 검색
    PageResult<SearchProductResult> pageResult =
        productSearchOutboundPort.search(command);

    // 4) port Result를 adapters 응답 Response로 변환
    return pageResult.mapItems(SearchProductsResponse::from);
  }

  private void validateObject(SearchProductsRequest request) {
    if (request == null) {
      throw new ProductCustomException(
          ProductExceptionCode.REQUIRED_OBJECTS,
          "SearchProductsRequest 객체가 필요합니다.");
    }

    boolean hasSearchCondition =
        hasText(request.getTitle())
            || request.getCategory() != null
            || (request.getTags() != null && !request.getTags().isEmpty())
            || request.getMinPrice() != null
            || request.getMaxPrice() != null;
    if (!hasSearchCondition) {
      throw new ProductCustomException(
          ProductExceptionCode.REQUIRED_FIELDS,
          "검색 조건을 하나 이상 입력해야 합니다.");
    }
  }

  private boolean hasText(String value) {
    return value != null && !value.isBlank();
  }
}
