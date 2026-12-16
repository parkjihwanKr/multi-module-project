package com.memecommerce.commerce.catalog.infra.search.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.memecommerce.commerce.catalog.domain.exception.CommerceCatalogCustomException;
import com.memecommerce.commerce.catalog.port.search.usecase.request.SearchCatalogsRequest;
import com.memecommerce.common.domain.catalog.CatalogTag;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import software.amazon.awssdk.core.document.Document;
import software.amazon.awssdk.services.bedrockagentruntime.BedrockAgentRuntimeClient;
import software.amazon.awssdk.services.bedrockagentruntime.model.*;

class BedrockCommerceCatalogVectorSearchServiceImplV1Test {
  final BedrockAgentRuntimeClient client = mock(BedrockAgentRuntimeClient.class);
  final BedrockCommerceCatalogVectorSearchServiceImplV1 service =
      new BedrockCommerceCatalogVectorSearchServiceImplV1(client, "ABCDEFGHIJ", .5);

  @Test
  void retrievesWithFiltersAndPreservesOpaquePaginationToken() {
    when(client.retrieve(any(RetrieveRequest.class)))
        .thenReturn(
            RetrieveResponse.builder()
                .retrievalResults(
                    result("a", .9),
                    result("a", .8),
                    result("b", .1),
                    KnowledgeBaseRetrievalResult.builder().score(.8).build())
                .nextToken("next+/=")
                .build());
    var page =
        service.search(
            SearchCatalogsRequest.builder()
                .title("고양이 후드")
                .sourceType("PRODUCT")
                .tags(List.of(CatalogTag.fromCode("CUTE")))
                .colors(List.of("RED"))
                .sizes(List.of("S"))
                .limit(20)
                .nextToken("before+/=")
                .build());
    assertEquals(List.of("a"), page.getItems());
    assertEquals("next+/=", page.getNextCursor());
    assertTrue(page.isHasMore());
    var request = ArgumentCaptor.forClass(RetrieveRequest.class);
    verify(client).retrieve(request.capture());
    assertEquals("ABCDEFGHIJ", request.getValue().knowledgeBaseId());
    assertEquals("before+/=", request.getValue().nextToken());
    assertEquals("고양이 후드", request.getValue().retrievalQuery().text());
    var config = request.getValue().retrievalConfiguration().vectorSearchConfiguration();
    assertEquals(SearchType.SEMANTIC, config.overrideSearchType());
    assertEquals(20, config.numberOfResults());
    assertEquals(2, config.filter().andAll().size());
    var firstGroup = config.filter().andAll().get(0).andAll();
    assertEquals("documentType", firstGroup.get(0).equalsValue().key());
    assertEquals("TITLE", firstGroup.get(0).equalsValue().value().asString());
    assertEquals(2, firstGroup.get(2).orAll().size());
    assertEquals("tags", firstGroup.get(3).listContains().key());
  }

  @Test
  void invalidBedrockCursorIsClientErrorAndUpstreamFailuresAreServerErrors() {
    when(client.retrieve(any(RetrieveRequest.class)))
        .thenThrow(ValidationException.builder().message("bad token").build());
    var command = SearchCatalogsRequest.builder().title("후드").build();
    assertThrows(IllegalArgumentException.class, () -> service.search(command));
    when(client.retrieve(any(RetrieveRequest.class)))
        .thenThrow(new IllegalStateException("internal AWS detail"));
    var error = assertThrows(CommerceCatalogCustomException.class, () -> service.search(command));
    assertFalse(error.getMessage().contains("internal AWS detail"));
  }

  @Test
  void supportsMoreThanFiveOptionsWithoutExceedingFilterGroupLimit() {
    when(client.retrieve(any(RetrieveRequest.class)))
        .thenReturn(RetrieveResponse.builder().build());
    service.search(
        SearchCatalogsRequest.builder()
            .title("후드")
            .colors(List.of("RED", "BLUE", "YELLOW", "GREEN", "BLACK", "WHITE"))
            .build());
    var request = ArgumentCaptor.forClass(RetrieveRequest.class);
    verify(client).retrieve(request.capture());
    var options =
        request
            .getValue()
            .retrievalConfiguration()
            .vectorSearchConfiguration()
            .filter()
            .andAll()
            .get(3);
    assertEquals("PRODUCT", request.getValue().retrievalConfiguration().vectorSearchConfiguration()
        .filter().andAll().get(1).equalsValue().value().asString());
    assertEquals(2, options.orAll().size());
    assertEquals(5, options.orAll().get(0).orAll().size());
    assertEquals("WHITE", options.orAll().get(1).listContains().value().asString());
  }

  @Test
  void recommendationRetrievalUsesOnlyRecommendationDocuments() {
    var recommended =
        new BedrockCommerceCatalogVectorSearchServiceImplV1(
            client,
            "ABCDEFGHIJ",
            .5,
            com.memecommerce.commerce.catalog.port.search.usecase.CatalogSearchDocumentType
                .RECOMMENDATION);
    when(client.retrieve(any(RetrieveRequest.class)))
        .thenReturn(RetrieveResponse.builder().build());
    recommended.search(SearchCatalogsRequest.builder().title("집들이 선물").build());
    var request = ArgumentCaptor.forClass(RetrieveRequest.class);
    verify(client).retrieve(request.capture());
    var documentType =
        request
            .getValue()
            .retrievalConfiguration()
            .vectorSearchConfiguration()
            .filter()
            .andAll()
            .get(0)
            .equalsValue();
    assertEquals("documentType", documentType.key());
    assertEquals("RECOMMENDATION", documentType.value().asString());
  }

  private static KnowledgeBaseRetrievalResult result(String id, double score) {
    return KnowledgeBaseRetrievalResult.builder()
        .score(score)
        .metadata(Map.of("catalogId", Document.fromString(id)))
        .build();
  }
}
