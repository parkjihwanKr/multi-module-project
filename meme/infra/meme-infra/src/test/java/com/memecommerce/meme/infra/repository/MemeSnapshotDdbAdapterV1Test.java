package com.memecommerce.meme.infra.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.memecommerce.meme.domain.exception.MemeCustomException;
import com.memecommerce.meme.domain.exception.MemeExceptionCode;
import com.memecommerce.meme.infra.constants.MemeConstants;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.QueryRequest;
import software.amazon.awssdk.services.dynamodb.model.QueryResponse;

class MemeSnapshotDdbAdapterV1Test {
  @Test
  void queriesAllActivePagesAndExcludesDeletedMemes() {
    DynamoDbClient ddb = mock(DynamoDbClient.class);
    Map<String, AttributeValue> cursor = Map.of("id", AttributeValue.fromS("page-1"));
    when(ddb.query(any(QueryRequest.class))).thenReturn(
        QueryResponse.builder().lastEvaluatedKey(cursor).build(),
        QueryResponse.builder().items(
            active("b", false), active("deleted", true), active("a", false)).build());

    var adapter = new MemeSnapshotDdbAdapterV1(ddb, "table");
    var memes = adapter.getActiveMemes();

    assertEquals(java.util.List.of("a", "b"), memes.stream().map(meme -> meme.getId()).toList());
    ArgumentCaptor<QueryRequest> requests = ArgumentCaptor.forClass(QueryRequest.class);
    verify(ddb, times(2)).query(requests.capture());
    QueryRequest first = requests.getAllValues().get(0);
    assertEquals(MemeConstants.GSI_STATUS_UPDATED_AT, first.indexName());
    assertEquals("#status = :status", first.keyConditionExpression());
    assertEquals("ACTIVE", first.expressionAttributeValues().get(":status").s());
    assertFalse(Boolean.TRUE.equals(first.consistentRead()));
    assertEquals(cursor, requests.getAllValues().get(1).exclusiveStartKey());
  }

  @Test
  void rejectsInvalidCatalogDataWithDomainException() {
    DynamoDbClient ddb = mock(DynamoDbClient.class);
    when(ddb.query(any(QueryRequest.class))).thenReturn(QueryResponse.builder().items(
        Map.of("id", AttributeValue.fromS("invalid"), "status", AttributeValue.fromS("ACTIVE")))
        .build());

    var adapter = new MemeSnapshotDdbAdapterV1(ddb, "table");
    MemeCustomException failure = assertThrows(MemeCustomException.class, adapter::getActiveMemes);

    assertEquals(MemeExceptionCode.INVALID_CATALOG_DATA, failure.getCode());
  }

  private Map<String, AttributeValue> active(String id, boolean deleted) {
    return Map.of(
        "id", AttributeValue.fromS(id),
        "name", AttributeValue.fromS("Active"),
        "description", AttributeValue.fromS("Public description"),
        "status", AttributeValue.fromS("ACTIVE"),
        "updatedAt", AttributeValue.fromN("1000"),
        "isDeleted", AttributeValue.fromBool(deleted),
        "allowDerivative", AttributeValue.fromBool(true));
  }
}

