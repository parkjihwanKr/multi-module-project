package com.memecommerce.commerce.catalog.adatpers.lambda.search;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.memecommerce.commerce.catalog.port.search.service.CommerceCatalogSearchServiceV1;
import com.memecommerce.commerce.catalog.port.search.usecase.request.SearchCatalogsRequest;
import com.memecommerce.common.domain.catalog.CatalogTag;
import com.memecommerce.common.pagination.PageResult;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;

class SearchRecommendedCommerceCatalogPageHandlerTest {
  private final CommerceCatalogSearchServiceV1 service = mock(CommerceCatalogSearchServiceV1.class);
  private final SearchRecommendedCommerceCatalogPageHandler handler = new SearchRecommendedCommerceCatalogPageHandler(service);

  @ParameterizedTest
  @ValueSource(strings = {"PRODUCT", "EMOJI", "MEME_EMOJI"})
  void acceptsAllFiveFieldsWithoutLegacyQuery(String type) {
    when(service.search(any())).thenReturn(PageResult.empty());
    var result = handler.handleRequest(event(Map.of("name", "고양이", "description", "큐트한 표정",
        "type", type, "category", "DIGITAL", "tags", "CUTE,ROMANTIC", "limit", "5")), null);
    assertEquals(200, result.getStatusCode());
    var captured = ArgumentCaptor.forClass(SearchCatalogsRequest.class);
    verify(service).search(captured.capture());
    var query = captured.getValue();
    assertEquals("상품명: 고양이\n설명: 큐트한 표정", query.getTitle());
    assertEquals(type, query.getSourceType());
    assertEquals("DIGITAL", query.getCategory());
    assertEquals(List.of(CatalogTag.CUTE, CatalogTag.ROMANTIC), query.getTags());
    assertEquals(5, query.getLimit());
  }

  @Test
  void allowsFiltersOnlyAndPreservesLegacyQuery() {
    when(service.search(any())).thenReturn(PageResult.empty());
    assertEquals(200, handler.handleRequest(event(Map.of("type", "MEME_EMOJI", "tags", "CUTE")), null).getStatusCode());
    verify(service).search(argThat(query -> query.getTitle().equals("밈모지\n귀여운")));
    assertEquals(200, handler.handleRequest(event(Map.of("q", "큐트한 밈모지 추천")), null).getStatusCode());
    verify(service).search(argThat(query -> query.getTitle().equals("큐트한 밈모지 추천")));
    assertEquals(400, new SearchCommerceCatalogHandler(service)
        .handleRequest(event(Map.of("name", "고양이")), null).getStatusCode());
  }

  @Test
  void rejectsInvalidStructuredInputsBeforeSearch() {
    for (var params : List.of(Map.<String, String>of(), Map.of("name", "가".repeat(101)),
        Map.of("description", "가".repeat(701)), Map.of("type", "UNKNOWN"),
        Map.of("type", "EMOJI", "category", "UNKNOWN"), Map.of("type", "MEME_EMOJI", "tags", "UNKNOWN"))) {
      assertEquals(400, handler.handleRequest(event(params), null).getStatusCode());
    }
    verifyNoInteractions(service);
  }

  private APIGatewayV2HTTPEvent event(Map<String, String> params) {
    var event = new APIGatewayV2HTTPEvent();
    event.setQueryStringParameters(params);
    return event;
  }
}
