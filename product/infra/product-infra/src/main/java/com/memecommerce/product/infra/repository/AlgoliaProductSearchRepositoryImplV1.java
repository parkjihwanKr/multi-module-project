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

public class AlgoliaProductSearchRepositoryImplV1 implements ProductSearchRepositoryV1 {

  private final HttpClient httpClient;
  private final String algoliaApplicationId;
  private final String algoliaSearchApiKey;
  private final String productSearchIndexName;
  private final AlgoliaProductSearchRequestMapper requestMapper;
  private final AlgoliaProductSearchResponseMapper responseMapper;

  public AlgoliaProductSearchRepositoryImplV1(
      HttpClient httpClient,
      ObjectMapper objectMapper,
      String algoliaApplicationId,
      String algoliaSearchApiKey,
      String productSearchIndexName
  ) {
    this.httpClient = httpClient;
    this.algoliaApplicationId = algoliaApplicationId;
    this.algoliaSearchApiKey = algoliaSearchApiKey;
    this.productSearchIndexName = productSearchIndexName;
    this.requestMapper =
        new AlgoliaProductSearchRequestMapper(
            objectMapper, algoliaApplicationId, algoliaSearchApiKey, productSearchIndexName);
    this.responseMapper = new AlgoliaProductSearchResponseMapper(objectMapper, new ProductSearchJsonReader());
  }

  @Override
  public PageResult<SearchProductResult> search(SearchProductsCommand command) {
    validateCommand(command);

    try {
      HttpResponse<String> response =
          httpClient.send(
              toHttpRequest(command),
              HttpResponse.BodyHandlers.ofString());
      validateResponse(response);
      return responseMapper.toPageResult(response.body());
    } catch (IOException e) {
      throw new ProductCustomException(
          ProductExceptionCode.PRODUCT_SEARCH_FAILED,
          "상품 검색 처리 중 Algolia 통신 오류가 발생했습니다.");
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new ProductCustomException(
          ProductExceptionCode.PRODUCT_SEARCH_FAILED,
          "상품 검색 처리 중 Algolia 요청이 중단되었습니다.");
    } catch (ProductCustomException e) {
      throw e;
    } catch (RuntimeException e) {
      throw new ProductCustomException(
          ProductExceptionCode.PRODUCT_SEARCH_FAILED,
          "상품 검색 처리 중 오류가 발생했습니다.");
    }
  }

  private HttpRequest toHttpRequest(SearchProductsCommand command) {
    return HttpRequest.newBuilder(requestMapper.toUri())
        .header(requestMapper.applicationIdHeaderName(), requestMapper.getAlgoliaApplicationId())
        .header(requestMapper.apiKeyHeaderName(), requestMapper.getAlgoliaSearchApiKey())
        .header(requestMapper.contentTypeHeaderName(), requestMapper.contentType())
        .POST(HttpRequest.BodyPublishers.ofString(requestMapper.toRequestBody(command)))
        .build();
  }

  private void validateResponse(HttpResponse<String> response) {
    if (response.statusCode() >= 200 && response.statusCode() < 300) {
      return;
    }
    throw new ProductCustomException(
        ProductExceptionCode.PRODUCT_SEARCH_FAILED,
        "Algolia 상품 검색 요청에 실패했습니다.");
  }

  private void validateCommand(SearchProductsCommand command) {
    if (command == null) {
      throw new ProductCustomException(
          ProductExceptionCode.REQUIRED_OBJECTS,
          "SearchProductsCommand 객체가 필요합니다.");
    }
    requireText("algoliaApplicationId", algoliaApplicationId);
    requireText("algoliaSearchApiKey", algoliaSearchApiKey);
    requireText("productSearchIndexName", productSearchIndexName);
  }

  private void requireText(String fieldName, String value) {
    if (!ProductSearchPageSupport.hasText(value)) {
      throw new ProductCustomException(
          ProductExceptionCode.REQUIRED_FIELDS,
          fieldName + "은 필수입니다.");
    }
  }
}
