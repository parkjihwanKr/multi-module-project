package com.memecommerce.commerce.catalog.adatpers.lambda.search;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.memecommerce.commerce.catalog.port.search.service.CommerceCatalogSearchServiceV1;
import com.memecommerce.commerce.catalog.port.search.usecase.request.SearchCatalogsRequest;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.common.error.exception.BusinessException;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;

class SearchCommerceCatalogHandlerTest {
  final CommerceCatalogSearchServiceV1 service = mock(CommerceCatalogSearchServiceV1.class);
  final SearchCommerceCatalogHandler handler = new SearchCommerceCatalogHandler(service);

  @Test
  void parsesProductFiltersAndCursorWithoutChatbotRequest() {
    when(service.search(any())).thenReturn(PageResult.empty());
    var result =
        handler.handleRequest(
            event(
                Map.of(
                    "q",
                    "고양이 후드",
                    "type",
                    "PRODUCT",
                    "status",
                    "COMING_SOON",
                    "tags",
                    "CUTE",
                    "colors",
                    "RED",
                    "sizes",
                    "S",
                    "nextToken",
                    "opaque+/=",
                    "limit",
                    "20")),
            null);
    assertEquals(200, result.getStatusCode());
    assertTrue(result.getBody().contains("items"));
    var command = ArgumentCaptor.forClass(SearchCatalogsRequest.class);
    verify(service).search(command.capture());
    assertEquals("opaque+/=", command.getValue().getNextToken());
    assertEquals("COMING_SOON", command.getValue().getStatus());
    assertEquals("RED", command.getValue().getColors().get(0));
  }

  @Test
  void noMatchingProductReturnsSuccessfulEmptyList() throws Exception {
    when(service.search(any())).thenReturn(PageResult.empty());
    var result = handler.handleRequest(
        event(Map.of("q", "상품", "limit", "20", "sort", "RELEVANCE")), null);
    var body = com.memecommerce.platform.json.JsonMapperFactory.defaultMapper()
        .readTree(result.getBody());

    assertEquals(200, result.getStatusCode());
    assertTrue(body.path("ok").asBoolean());
    assertTrue(body.path("data").path("items").isArray());
    assertEquals(0, body.path("data").path("items").size());
    assertFalse(body.path("data").path("hasMore").asBoolean());
    assertFalse(body.has("error"));
  }

  @Test
  void rejectsUnsupportedSortAndInvalidOptionsBeforeSearching() {
    for (var params :
        java.util.List.of(
            Map.of("sort", "PRICE_ASC"),
            Map.of("status", "DELETED"),
            Map.of("colors", "UNKNOWN_COLOR"),
            Map.of("minPrice", "-1"),
            Map.of("limit", "51"))) {
      assertEquals(400, handler.handleRequest(event(params), null).getStatusCode());
    }
    verifyNoInteractions(service);
  }

  @Test
  void hidesInfrastructureErrorDetails() {
    when(service.search(any())).thenThrow(new IllegalStateException("private resource ARN"));
    var result = handler.handleRequest(event(Map.of("q", "후드")), null);
    assertEquals(500, result.getStatusCode());
    assertFalse(result.getBody().contains("private resource"));
  }

  @ParameterizedTest
  @ValueSource(ints = {400, 401, 403, 404, 409, 429, 500, 502})
  void preservesDeclaredHttpStatusEvenWhenErrorCodeHasNoStatusKeywords(int status) {
    when(service.search(any())).thenThrow(new CatalogFailure(status));
    var result = handler.handleRequest(event(Map.of("q", "후드")), null);
    assertEquals(status, result.getStatusCode());
    assertTrue(result.getBody().contains("COMMERCE-CATALOG-001"));
    assertTrue(result.getBody().contains("요청을 처리하지 못했습니다."));
    var recommended = new SearchRecommendedCommerceCatalogPageHandler(service);
    assertEquals(status,
        recommended.handleRequest(event(Map.of("q", "집들이 선물")), null).getStatusCode());
  }

  @ParameterizedTest
  @ValueSource(ints = {400, 401, 403, 404, 409, 429, 500, 502})
  void preservesPlatformExceptionStatusForSearchAndRecommendations(int status) {
    when(service.search(any())).thenThrow(
        new com.memecommerce.common.api.exception.CustomException(status, "S3-001", "파일 저장소 요청 처리에 실패했습니다."));
    var result = handler.handleRequest(event(Map.of("q", "상품#1")), null);
    assertEquals(status, result.getStatusCode());
    assertTrue(result.getBody().contains("S3-001"));
    assertEquals(status, new SearchRecommendedCommerceCatalogPageHandler(service)
        .handleRequest(event(Map.of("q", "상품 추천")), null).getStatusCode());
  }

  private static final class CatalogFailure extends BusinessException {
    private CatalogFailure(int status) {
      super("COMMERCE-CATALOG-001", "요청을 처리하지 못했습니다.", status);
    }
  }

  @Test
  void recommendationHandlerUsesTheSameValidatedQueryContract() {
    when(service.search(any())).thenReturn(PageResult.empty());
    var recommended = new SearchRecommendedCommerceCatalogPageHandler(service);
    assertEquals(
        200, recommended.handleRequest(event(Map.of("q", "집들이 선물")), null).getStatusCode());
    assertEquals(400, recommended.handleRequest(event(Map.of()), null).getStatusCode());
    var command = ArgumentCaptor.forClass(SearchCatalogsRequest.class);
    verify(service).search(command.capture());
    assertEquals("집들이 선물", command.getValue().getTitle());
  }

  private static APIGatewayV2HTTPEvent event(Map<String, String> params) {
    return APIGatewayV2HTTPEvent.builder().withQueryStringParameters(params).build();
  }
}
