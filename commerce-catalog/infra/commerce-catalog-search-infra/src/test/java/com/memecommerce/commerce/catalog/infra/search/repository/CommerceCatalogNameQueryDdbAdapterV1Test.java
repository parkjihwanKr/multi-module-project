package com.memecommerce.commerce.catalog.infra.search.repository;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.memecommerce.commerce.catalog.port.search.usecase.query.GetCommerceCatalogNamePageQuery;
import com.memecommerce.common.domain.catalog.CatalogSearchText;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.*;

class CommerceCatalogNameQueryDdbAdapterV1Test {

  @Test
  void queriesTheNormalizedNamePartitionAndUsesOnlyItsOwnContinuationKey() {
    var client = mock(DynamoDbClient.class);
    var adapter = new CommerceCatalogNameQueryDdbAdapterV1(client, "catalog");
    String key = CatalogSearchText.nameKey("ＣＡＴ 키링");
    when(client.query(any(QueryRequest.class)))
        .thenReturn(
            QueryResponse.builder()
                .items(List.of(Map.of("id", AttributeValue.fromS("PRODUCT#next"))))
                .lastEvaluatedKey(
                    Map.of(
                        "searchNameKey",
                        AttributeValue.fromS(key),
                        "id",
                        AttributeValue.fromS("PRODUCT#next")))
                .build());

    var result =
        adapter.getExactNamePage(GetCommerceCatalogNamePageQuery.of(key, "PRODUCT#before", 20));
    assertEquals(List.of("PRODUCT#next"), result.getItems());
    assertEquals("PRODUCT#next", result.getNextCursor());
    assertTrue(result.isHasMore());
    var request = ArgumentCaptor.forClass(QueryRequest.class);
    verify(client).query(request.capture());
    assertEquals("SearchNameIndex", request.getValue().indexName());
    assertEquals(key, request.getValue().exclusiveStartKey().get("searchNameKey").s());
    assertEquals(key, request.getValue().expressionAttributeValues().get(":nameKey").s());
    verifyNoMoreInteractions(client);
  }

  @Test
  void queriesPublicStatusWithAllIndexKeysEvenWhenFilteredPageHasNoItems() {
    var client = mock(DynamoDbClient.class);
    var adapter = new CommerceCatalogNameQueryDdbAdapterV1(client, "catalog");
    var key = Map.of(
        "id", AttributeValue.fromS("EMOJI#one"),
        "sourceStatus", AttributeValue.fromS("EMOJI#ON_SALE"),
        "updatedAt", AttributeValue.fromS("2026-12-09T03:00:00Z"));
    when(client.query(any(QueryRequest.class))).thenReturn(
        QueryResponse.builder().lastEvaluatedKey(key).build(),
        QueryResponse.builder().items(Map.of(
            "id", AttributeValue.fromS("EMOJI#two"),
            "name", AttributeValue.fromS("이모지-02"))).build());

    var first = adapter.getPublicTitlePage("EMOJI#ON_SALE", "", 200);
    assertTrue(first.getItems().isEmpty());
    assertTrue(first.isHasMore());
    var second = adapter.getPublicTitlePage("EMOJI#ON_SALE", first.getNextCursor(), 200);
    assertEquals("이모지-02", second.getItems().get(0).title());
    assertFalse(second.isHasMore());

    var requests = ArgumentCaptor.forClass(QueryRequest.class);
    verify(client, times(2)).query(requests.capture());
    assertEquals("SourceStatusUpdatedAtIndex", requests.getValue().indexName());
    assertEquals(key, requests.getValue().exclusiveStartKey());
  }
}
