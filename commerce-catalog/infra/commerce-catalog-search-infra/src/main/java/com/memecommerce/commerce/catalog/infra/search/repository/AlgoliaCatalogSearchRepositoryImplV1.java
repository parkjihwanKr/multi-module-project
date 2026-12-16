package com.memecommerce.commerce.catalog.infra.search.repository;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.commerce.catalog.domain.exception.CommerceCatalogCustomException;
import com.memecommerce.commerce.catalog.domain.exception.CommerceCatalogExceptionCode;
import com.memecommerce.commerce.catalog.infra.search.doc.CatalogSearchJsonReader;
import com.memecommerce.commerce.catalog.infra.search.doc.CatalogSearchPageSupport;
import com.memecommerce.commerce.catalog.infra.search.mapper.AlgoliaCatalogSearchRequestMapper;
import com.memecommerce.commerce.catalog.infra.search.mapper.AlgoliaCatalogSearchResponseMapper;
import com.memecommerce.commerce.catalog.port.search.usecase.request.SearchCatalogsRequest;
import com.memecommerce.commerce.catalog.port.search.usecase.result.SearchCatalogResult;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.platform.json.JsonMapperFactory;
import java.io.IOException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

public class AlgoliaCatalogSearchRepositoryImplV1 {

  private final HttpClient httpClient;
  private final String algoliaApplicationId;
  private final String algoliaSearchApiKey;
  private final String CatalogSearchIndexName;
  private final AlgoliaCatalogSearchRequestMapper requestMapper;
  private final AlgoliaCatalogSearchResponseMapper responseMapper;

  public AlgoliaCatalogSearchRepositoryImplV1(
      HttpClient httpClient,
      String algoliaApplicationId,
      String algoliaSearchApiKey,
      String catalogSearchIndexName
  ) {
    this(
        httpClient,
        JsonMapperFactory.externalApiMapper(),
        algoliaApplicationId,
        algoliaSearchApiKey,
        catalogSearchIndexName);
  }

  public AlgoliaCatalogSearchRepositoryImplV1(
      HttpClient httpClient,
      ObjectMapper objectMapper,
      String algoliaApplicationId,
      String algoliaSearchApiKey,
      String CatalogSearchIndexName
  ) {
    this.httpClient = httpClient;
    this.algoliaApplicationId = algoliaApplicationId;
    this.algoliaSearchApiKey = algoliaSearchApiKey;
    this.CatalogSearchIndexName = CatalogSearchIndexName;
    this.requestMapper =
        new AlgoliaCatalogSearchRequestMapper(
            objectMapper, algoliaApplicationId, algoliaSearchApiKey, CatalogSearchIndexName);
    this.responseMapper = new AlgoliaCatalogSearchResponseMapper(objectMapper, new CatalogSearchJsonReader());
  }

  public PageResult<SearchCatalogResult> search(SearchCatalogsRequest command) {
    validateCommand(command);

    try {
      HttpResponse<String> response =
          httpClient.send(
              toHttpRequest(command),
              HttpResponse.BodyHandlers.ofString());
      validateResponse(response);
      return responseMapper.toPageResult(response.body());
    } catch (IOException e) {
      throw new CommerceCatalogCustomException(
          CommerceCatalogExceptionCode.SEARCH_FAILED,
          "상품 검색 처리 중 Algolia 통신 오류가 발생했습니다.");
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new CommerceCatalogCustomException(
          CommerceCatalogExceptionCode.SEARCH_FAILED,
          "상품 검색 처리 중 Algolia 요청이 중단되었습니다.");
    } catch (CommerceCatalogCustomException e) {
      throw e;
    } catch (RuntimeException e) {
      throw new CommerceCatalogCustomException(
          CommerceCatalogExceptionCode.SEARCH_FAILED,
          "상품 검색 처리 중 오류가 발생했습니다.");
    }
  }

  private HttpRequest toHttpRequest(SearchCatalogsRequest command) {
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
    throw new CommerceCatalogCustomException(
        CommerceCatalogExceptionCode.SEARCH_FAILED,
        "Algolia 상품 검색 요청에 실패했습니다.");
  }

  private void validateCommand(SearchCatalogsRequest command) {
    if (command == null) {
      throw new CommerceCatalogCustomException(
          CommerceCatalogExceptionCode.REQUIRED_OBJECTS,
          "SearchCatalogsCommand 객체가 필요합니다.");
    }
    requireText("algoliaApplicationId", algoliaApplicationId);
    requireText("algoliaSearchApiKey", algoliaSearchApiKey);
    requireText("CatalogSearchIndexName", CatalogSearchIndexName);
  }

  private void requireText(String fieldName, String value) {
    if (!CatalogSearchPageSupport.hasText(value)) {
      throw new CommerceCatalogCustomException(
          CommerceCatalogExceptionCode.REQUIRED_FIELDS,
          fieldName + "은 필수입니다.");
    }
  }
}
