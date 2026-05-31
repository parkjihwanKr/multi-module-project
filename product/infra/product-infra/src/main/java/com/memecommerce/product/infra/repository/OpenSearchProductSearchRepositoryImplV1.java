package com.memecommerce.product.infra.repository;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.product.domain.exception.ProductCustomException;
import com.memecommerce.product.domain.exception.ProductExceptionCode;
import com.memecommerce.product.infra.mapper.OpenSearchProductSearchRequestMapper;
import com.memecommerce.product.infra.mapper.OpenSearchProductSearchResponseMapper;
import com.memecommerce.product.infra.search.ProductSearchDocument;
import com.memecommerce.product.infra.search.ProductSearchPageSupport;
import com.memecommerce.product.port.repository.ProductSearchRepositoryV1;
import com.memecommerce.product.port.usecase.command.SearchProductsCommand;
import com.memecommerce.product.port.usecase.result.SearchProductResult;
import java.io.IOException;
import lombok.RequiredArgsConstructor;
import org.opensearch.client.opensearch.OpenSearchClient;
import org.opensearch.client.opensearch.core.SearchRequest;
import org.opensearch.client.opensearch.core.SearchResponse;

@RequiredArgsConstructor
public class OpenSearchProductSearchRepositoryImplV1 implements ProductSearchRepositoryV1 {

  private final OpenSearchClient openSearchClient;
  private final String productSearchIndexName;

  @Override
  public PageResult<SearchProductResult> search(SearchProductsCommand command) {
    // 1) 검색 Command 검증
    validateCommand(command);

    OpenSearchProductSearchRequestMapper requestMapper =
        new OpenSearchProductSearchRequestMapper(productSearchIndexName);

    OpenSearchProductSearchResponseMapper responseMapper =
        new OpenSearchProductSearchResponseMapper();

    // 2) OpenSearch 요청 생성
    SearchRequest request = requestMapper.toSearchRequest(command);

    try {
      // 3) OpenSearch 검색 실행
      SearchResponse<ProductSearchDocument> response =
          openSearchClient.search(request, ProductSearchDocument.class);

      // 4) 검색 결과 PageResult 변환
      return responseMapper.toPageResult(response, command);

    } catch (ProductCustomException e) {
      throw e;
    } catch (IOException e) {
      // 5) OpenSearch 통신 오류 처리
      throw new ProductCustomException(
          ProductExceptionCode.PRODUCT_SEARCH_FAILED,
          "상품 검색 처리 중 OpenSearch 통신 오류가 발생했습니다.");
    } catch (RuntimeException e) {
      // 6) OpenSearch 검색 처리 오류 처리
      throw new ProductCustomException(
          ProductExceptionCode.PRODUCT_SEARCH_FAILED,
          "상품 검색 처리 중 오류가 발생했습니다.");
    }
  }

  private void validateCommand(SearchProductsCommand command) {
    // 1) Command 필수 여부 검증
    if (command == null) {
      throw new ProductCustomException(
          ProductExceptionCode.REQUIRED_OBJECTS,
          "SearchProductsCommand의 객체가 들어오지 않았습니다.");
    }

    // 2) index 이름 검증
    if (!ProductSearchPageSupport.hasText(productSearchIndexName)) {
      throw new ProductCustomException(
          ProductExceptionCode.REQUIRED_FIELDS,
          "productSearchIndexName은 필수입니다.");
    }
  }
}