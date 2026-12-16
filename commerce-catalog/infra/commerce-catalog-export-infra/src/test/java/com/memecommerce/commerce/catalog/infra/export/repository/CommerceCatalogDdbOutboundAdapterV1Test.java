package com.memecommerce.commerce.catalog.infra.export.repository;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.memecommerce.commerce.catalog.domain.exception.CommerceCatalogCustomException;
import com.memecommerce.commerce.catalog.infra.export.validator.CommerceCatalogOutboundValidator;
import java.util.Map;
import java.util.HashMap;
import java.io.IOException;
import com.memecommerce.commerce.catalog.domain.exception.CommerceCatalogExceptionCode;
import software.amazon.awssdk.core.exception.SdkClientException;
import software.amazon.awssdk.services.dynamodb.model.DynamoDbException;
import software.amazon.awssdk.services.dynamodb.model.ProvisionedThroughputExceededException;
import software.amazon.awssdk.services.dynamodb.model.ResourceNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.GetItemResponse;

@ExtendWith(MockitoExtension.class)
class CommerceCatalogDdbOutboundAdapterV1Test {

  @Mock
  private DynamoDbClient dynamoDbClient;

  @Test
  void allowsMemeEmojiPaymentPendingForOrderPreparation() {
    when(dynamoDbClient.getItem(any(GetItemRequest.class)))
        .thenReturn(response("MEME_EMOJI", "PAYMENT_PENDING"));

    CommerceCatalogDdbOutboundAdapterV1 adapter = adapter();

    assertDoesNotThrow(() -> adapter.findByTarget("meme-emoji-1", "MEME_EMOJI"));
  }

  @Test
  void rejectsPaymentPendingForEmojiOrderPreparation() {
    when(dynamoDbClient.getItem(any(GetItemRequest.class)))
        .thenReturn(response("EMOJI", "PAYMENT_PENDING"));

    CommerceCatalogDdbOutboundAdapterV1 adapter = adapter();

    assertThrows(CommerceCatalogCustomException.class,
        () -> adapter.findByTarget("emoji-1", "EMOJI"));
  }

  @Test
  void throttleAndNetworkFailureRemainRetryableWithOriginalCause() {
    var failure = ProvisionedThroughputExceededException.builder().message("capacity").build();
    when(dynamoDbClient.getItem(any(GetItemRequest.class))).thenThrow(failure);
    var error = assertThrows(CommerceCatalogCustomException.class, () -> adapter().findByTarget("item", "EMOJI"));
    assertTrue(error.isRetryable());
    assertSame(failure, error.getCause());
    when(dynamoDbClient.getItem(any(GetItemRequest.class))).thenThrow(
        SdkClientException.builder().cause(new IOException("connection reset")).message("network").build());
    assertTrue(assertThrows(CommerceCatalogCustomException.class,
        () -> adapter().findByTarget("item", "EMOJI")).isRetryable());
  }

  @Test
  void missingTableAndAccessDeniedArePermanentInfrastructureFailures() {
    when(dynamoDbClient.getItem(any(GetItemRequest.class))).thenThrow(ResourceNotFoundException.builder().build());
    var error = assertThrows(CommerceCatalogCustomException.class, () -> adapter().findByTarget("item", "EMOJI"));
    assertFalse(error.isRetryable());
    assertEquals(CommerceCatalogExceptionCode.DDB_PERMANENT_FAILURE.getCode(), error.getErrorCode());
    when(dynamoDbClient.getItem(any(GetItemRequest.class))).thenThrow(DynamoDbException.builder().statusCode(403).build());
    assertFalse(assertThrows(CommerceCatalogCustomException.class,
        () -> adapter().findByTarget("item", "EMOJI")).isRetryable());
  }

  @Test
  void malformedPriceAndMissingRequiredPriceDoNotTriggerOrderRetry() {
    var item = new HashMap<>(response("EMOJI", "ON_SALE").item());
    item.put("price", AttributeValue.fromN("invalid-price"));
    when(dynamoDbClient.getItem(any(GetItemRequest.class))).thenReturn(GetItemResponse.builder().item(item).build());
    var error = assertThrows(CommerceCatalogCustomException.class, () -> adapter().findByTarget("item", "EMOJI"));
    assertFalse(error.isRetryable());
    assertEquals(CommerceCatalogExceptionCode.INVALID_STORED_CATALOG.getCode(), error.getErrorCode());
    item.remove("price");
    when(dynamoDbClient.getItem(any(GetItemRequest.class))).thenReturn(GetItemResponse.builder().item(item).build());
    assertFalse(assertThrows(CommerceCatalogCustomException.class,
        () -> adapter().findByTarget("item", "EMOJI")).isRetryable());
  }

  private CommerceCatalogDdbOutboundAdapterV1 adapter() {
    return new CommerceCatalogDdbOutboundAdapterV1(
        dynamoDbClient, "commerce-catalog", new CommerceCatalogOutboundValidator());
  }

  private static GetItemResponse response(String sourceType, String status) {
    return GetItemResponse.builder().item(Map.ofEntries(
        Map.entry("id", AttributeValue.fromS(sourceType + "#item-1")),
        Map.entry("sourceId", AttributeValue.fromS("item-1")),
        Map.entry("sourceType", AttributeValue.fromS(sourceType)),
        Map.entry("catalogType", AttributeValue.fromS("EMOJI_ITEM")),
        Map.entry("status", AttributeValue.fromS(status)),
        Map.entry("catalogStatus", AttributeValue.fromS("EMOJI_ITEM#" + status)),
        Map.entry("sourceStatus", AttributeValue.fromS(sourceType + "#" + status)),
        Map.entry("ownerSub", AttributeValue.fromS("owner-1")),
        Map.entry("name", AttributeValue.fromS("밈모지")),
        Map.entry("description", AttributeValue.fromS("설명")),
        Map.entry("price", AttributeValue.fromN("100")))).build();
  }
}
