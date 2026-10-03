package com.memecommerce.cart.infra.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.doThrow;

import com.memecommerce.cart.domain.entity.Cart;
import com.memecommerce.cart.domain.entity.CartItemType;
import com.memecommerce.cart.domain.exception.CartCustomException;
import com.memecommerce.cart.domain.exception.CartExceptionCode;
import com.memecommerce.cart.domain.factory.CartFactory;
import com.memecommerce.cart.infra.ddb.schema.CartDdbConstants;
import com.memecommerce.cart.infra.validator.CartValidator;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.QueryRequest;
import software.amazon.awssdk.services.dynamodb.model.QueryResponse;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.GetItemResponse;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsRequest;
import software.amazon.awssdk.services.dynamodb.model.TransactionCanceledException;
import software.amazon.awssdk.services.dynamodb.model.CancellationReason;

class CartTxnRepositoryImplV1Test {
  private final DynamoDbClient ddb = mock(DynamoDbClient.class);
  private final CartTxnRepositoryImplV1 repository =
      new CartTxnRepositoryImplV1(ddb, "carts", new CartValidator());
  private final Cart cart = new CartFactory().of("buyer", CartItemType.EMOJI,
      "emoji-1", "이모지", "image-key", BigDecimal.valueOf(100), Instant.now());

  @Test
  void createWritesCartAndUniqueTargetMarkerAtomically() {
    when(ddb.query(any(QueryRequest.class))).thenReturn(QueryResponse.builder().items(List.of()).build());

    repository.create(cart);

    ArgumentCaptor<TransactWriteItemsRequest> request =
        ArgumentCaptor.forClass(TransactWriteItemsRequest.class);
    verify(ddb).transactWriteItems(request.capture());
    assertEquals(3, request.getValue().transactItems().size());
    Map<String, AttributeValue> cartItem = request.getValue().transactItems().get(0).put().item();
    assertFalse(cartItem.containsKey("quantity"));
    assertFalse(cartItem.containsKey("totalPrice"));
    assertEquals("100", cartItem.get("unitPrice").n());
    assertEquals("CART_ACTIVE#buyer#EMOJI#emoji-1",
        request.getValue().transactItems().get(1).put().item().get("id").s());
    assertEquals("attribute_not_exists(id)",
        request.getValue().transactItems().get(1).put().conditionExpression());
  }

  @Test
  void createRejectsExistingActiveLegacyCart() {
    when(ddb.query(any(QueryRequest.class))).thenReturn(QueryResponse.builder()
        .items(Map.of(CartDdbConstants.FIELD_STATUS, AttributeValue.fromS("ACTIVE"))).build());

    CartCustomException error = assertThrows(CartCustomException.class,
        () -> repository.create(cart));

    assertEquals(CartExceptionCode.ALREADY_IN_CART.getErrorCode(), error.getErrorCode());
    verify(ddb, never()).transactWriteItems(any(TransactWriteItemsRequest.class));
  }

  @Test
  void createRejectsConcurrentDuplicateAtMarkerWrite() {
    when(ddb.query(any(QueryRequest.class))).thenReturn(QueryResponse.builder().items(List.of()).build());
    doThrow(TransactionCanceledException.builder().cancellationReasons(
        CancellationReason.builder().code("None").build(),
        CancellationReason.builder().code("ConditionalCheckFailed").build(),
        CancellationReason.builder().code("None").build()).build())
        .when(ddb).transactWriteItems(any(TransactWriteItemsRequest.class));

    CartCustomException error = assertThrows(CartCustomException.class,
        () -> repository.create(cart));

    assertEquals(CartExceptionCode.ALREADY_IN_CART.getErrorCode(), error.getErrorCode());
  }

  @Test
  void deleteRemovesTheMarkerOwnedByTheCart() {
    when(ddb.getItem(any(GetItemRequest.class))).thenReturn(GetItemResponse.builder()
        .item(Map.of(CartDdbConstants.FIELD_TARGET_CART_ID, AttributeValue.fromS(cart.getId())))
        .build());

    repository.hardDeleteByIdList(List.of(cart), cart.getUserSub(), Instant.now());

    ArgumentCaptor<TransactWriteItemsRequest> request =
        ArgumentCaptor.forClass(TransactWriteItemsRequest.class);
    verify(ddb).transactWriteItems(request.capture());
    assertEquals(3, request.getValue().transactItems().size());
    assertEquals("CART_ACTIVE#buyer#EMOJI#emoji-1",
        request.getValue().transactItems().get(1).delete().key().get("id").s());
  }
}
