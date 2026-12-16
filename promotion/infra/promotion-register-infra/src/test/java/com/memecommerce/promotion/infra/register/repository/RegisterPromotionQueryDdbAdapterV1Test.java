package com.memecommerce.promotion.infra.register.repository;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.memecommerce.promotion.domain.entity.PromotionType;
import com.memecommerce.promotion.domain.exception.PromotionCustomException;
import com.memecommerce.promotion.infra.register.validator.RegisterPromotionValidator;
import java.util.Map;
import org.junit.jupiter.api.Test;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.QueryRequest;
import software.amazon.awssdk.services.dynamodb.model.QueryResponse;

class RegisterPromotionQueryDdbAdapterV1Test {
  private final DynamoDbClient client = mock(DynamoDbClient.class);
  private final RegisterPromotionQueryDdbAdapterV1 adapter =
      new RegisterPromotionQueryDdbAdapterV1(
          client, "promotions", new RegisterPromotionValidator());

  @Test
  void followsCursorWhenFilteredPageIsEmpty() {
    Map<String, AttributeValue> cursor = Map.of("id", AttributeValue.fromS("promotion-1"));
    when(client.query(any(QueryRequest.class)))
        .thenReturn(
            QueryResponse.builder().lastEvaluatedKey(cursor).build(),
            QueryResponse.builder()
                .items(Map.of("id", AttributeValue.fromS("promotion-2")))
                .build());

    assertTrue(adapter.existsByTargetIdAndType("product-1", PromotionType.TIME_SALE));

    verify(client)
        .query(
            org.mockito.ArgumentMatchers.argThat(
                (QueryRequest request) -> cursor.equals(request.exclusiveStartKey())));
  }

  @Test
  void returnsFalseWhenNoMatchingPromotionExists() {
    when(client.query(any(QueryRequest.class))).thenReturn(QueryResponse.builder().build());

    assertFalse(adapter.existsByTargetIdAndType("product-1", PromotionType.TIME_SALE));
  }

  @Test
  void rejectsBlankTargetBeforeQueryingDynamoDb() {
    assertThrows(
        PromotionCustomException.class,
        () -> adapter.existsByTargetIdAndType(" ", PromotionType.TIME_SALE));

    verifyNoInteractions(client);
  }
}
