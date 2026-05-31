package com.memecommerce.product.infra.repository;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.product.domain.exception.ProductCustomException;
import com.memecommerce.product.domain.exception.ProductExceptionCode;
import com.memecommerce.product.infra.mapper.AlgoliaProductSearchRequestMapper;
import com.memecommerce.product.infra.mapper.AlgoliaProductSearchResponseMapper;
import com.memecommerce.product.infra.search.ProductSearchJsonReader;
import com.memecommerce.product.infra.search.ProductSearchPageSupport;
import com.memecommerce.product.port.repository.ProductSearchRepositoryV1;
import com.memecommerce.product.port.usecase.command.SearchProductsCommand;
import com.memecommerce.product.port.usecase.result.SearchProductResult;
import java.io.IOException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class AlgoliaProductSearchRepositoryImplV1 implements ProductSearchRepositoryV1 {

  private final HttpClient httpClient;
  private final ObjectMapper objectMapper;
  private final String algoliaApplicationId;
  private final String algoliaSearchApiKey;
  private final String productSearchIndexName;

  @Override
  public PageResult<SearchProductResult> search(SearchProductsCommand command) {
    // 1) 검색 Command 검증
    validateCommand(command);

    AlgoliaProductSearchRequestMapper requestMapper =
        new AlgoliaProductSearchRequestMapper(
            objectMapper,
            algoliaApplicationId,
            algoliaSearchApiKey,
            productSearchIndexName);

    AlgoliaProductSearchResponseMapper responseMapper =
        new AlgoliaProductSearchResponseMapper(objectMapper, new ProductSearchJsonReader());

    // 2) Algolia 검색 요청 생성
    HttpRequest request = toHttpRequest(requestMapper, command);

    try {
      // 3) Algolia 검색 실행
      HttpResponse<String> response =
          httpClient.send(request, HttpResponse.BodyHandlers.ofString());

      // 4) Algolia 응답 상태 검증
      validateResponse(response);

      // 5) Algolia 응답을 PageResult로 변환
      return responseMapper.toPageResult(response.body());

    } catch (IOException e) {
      // 6) Algolia 통신 오류 처리
      throw new ProductCustomException(
          ProductExceptionCode.PRODUCT_SEARCH_FAILED,
          "상품 검색 처리 중 Algolia 통신 오류가 발생했습니다.");
    } catch (InterruptedException e) {
      // 7) Thread interrupt 상태 복구
      Thread.currentThread().interrupt();
      throw new ProductCustomException(
          ProductExceptionCode.PRODUCT_SEARCH_FAILED,
          "상품 검색 처리 중 Algolia 요청이 중단되었습니다.");
    } catch (ProductCustomException e) {
      throw e;
    } catch (RuntimeException e) {
      // 8) Algolia 검색 처리 오류 처리
      throw new ProductCustomException(
          ProductExceptionCode.PRODUCT_SEARCH_FAILED,
          "상품 검색 처리 중 오류가 발생했습니다.");
    }
  }

  private HttpRequest toHttpRequest(
      AlgoliaProductSearchRequestMapper requestMapper,
      SearchProductsCommand command
  ) {
    // 1) Algolia HTTP 요청 생성
    return HttpRequest.newBuilder(requestMapper.toUri())
        .header(requestMapper.applicationIdHeaderName(), requestMapper.getAlgoliaApplicationId())
        .header(requestMapper.apiKeyHeaderName(), requestMapper.getAlgoliaSearchApiKey())
        .header(requestMapper.contentTypeHeaderName(), requestMapper.contentType())
        .POST(HttpRequest.BodyPublishers.ofString(requestMapper.toRequestBody(command)))
        .build();
  }

  private void validateResponse(HttpResponse<String> response) {
    // 1) HTTP 성공 여부 검증
    if (response.statusCode() >= 200 && response.statusCode() < 300) {
      return;
    }

    throw new ProductCustomException(
        ProductExceptionCode.PRODUCT_SEARCH_FAILED,
        "Algolia 상품 검색 요청에 실패했습니다.");
  }

  private void validateCommand(SearchProductsCommand command) {
    // 1) Command 필수 여부 검증
    if (command == null) {
      throw new ProductCustomException(
          ProductExceptionCode.REQUIRED_OBJECTS,
          "SearchProductsCommand의 객체가 들어오지 않았습니다.");
    }

    // 2) Algolia Application ID 검증
    if (!ProductSearchPageSupport.hasText(algoliaApplicationId)) {
      throw new ProductCustomException(
          ProductExceptionCode.REQUIRED_FIELDS,
          "algoliaApplicationId는 필수입니다.");
    }

    // 3) Algolia Search API Key 검증
    if (!ProductSearchPageSupport.hasText(algoliaSearchApiKey)) {
      throw new ProductCustomException(
          ProductExceptionCode.REQUIRED_FIELDS,
          "algoliaSearchApiKey는 필수입니다.");
    }

    // 4) Algolia Index 이름 검증
    if (!ProductSearchPageSupport.hasText(productSearchIndexName)) {
      throw new ProductCustomException(
          ProductExceptionCode.REQUIRED_FIELDS,
          "productSearchIndexName은 필수입니다.");
    }
  }
}