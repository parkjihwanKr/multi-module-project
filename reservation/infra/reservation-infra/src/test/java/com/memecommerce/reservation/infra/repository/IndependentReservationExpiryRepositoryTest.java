package com.memecommerce.reservation.infra.repository;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.memecommerce.reservation.domain.entity.InventoryReservation;
import java.time.Instant;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.*;
import software.amazon.awssdk.services.dynamodb.paginators.QueryIterable;

class IndependentReservationExpiryRepositoryTest {
  private static final Instant NOW = Instant.parse("2026-10-10T00:00:00Z");
  private final DynamoDbClient ddb = mock(DynamoDbClient.class);

  @Test
  void followsContinuationKeyAfterPageContainingOnlyOrderReservations() {
    var key = Map.of("orderId", s("owned"), "status", s("HELD"), "expiresAt", n(NOW.toEpochMilli()));
    var owned = Map.of("orderId", s("owned"), "parentOrderId", s("order"));
    var independent = Map.of("orderId", s("independent"), "status", s("HELD"));
    when(ddb.query(any(QueryRequest.class))).thenReturn(
        QueryResponse.builder().items(owned).lastEvaluatedKey(key).build(),
        QueryResponse.builder().items(independent).build());
    when(ddb.queryPaginator(any(QueryRequest.class)))
        .thenAnswer(call -> new QueryIterable(ddb, call.getArgument(0)));
    var adapter = new InventoryReservationQueryRepositoryImplV1(ddb, "reservations");
    var pages = adapter.getExpiredIndependentReservationPages(NOW, 100).iterator();
    assertTrue(pages.next().isEmpty());
    assertEquals("independent", pages.next().get(0).getOrderId());
    assertFalse(pages.hasNext());
    var requests = ArgumentCaptor.forClass(QueryRequest.class);
    verify(ddb, times(2)).query(requests.capture());
    assertEquals(key, requests.getAllValues().get(1).exclusiveStartKey());
    assertEquals(100, requests.getAllValues().get(0).limit());
    assertEquals("StatusExpiresAtIndex", requests.getAllValues().get(0).indexName());
  }

  @Test
  void conditionalRetryDoesNotReleaseTwiceAndProtectsOrderOwnedReservations() {
    when(ddb.transactWriteItems(any(TransactWriteItemsRequest.class)))
        .thenThrow(cancelled("ConditionalCheckFailed", "None"));
    var adapter = new InventoryReservationTxnRepositoryImplV1(ddb, "reservations", "outbox");
    assertFalse(adapter.expireAndReleaseInventory(reservation(), NOW));
    var request = ArgumentCaptor.forClass(TransactWriteItemsRequest.class);
    verify(ddb).transactWriteItems(request.capture());
    var update = request.getValue().transactItems().get(0).update();
    assertTrue(update.conditionExpression().contains("attribute_not_exists(#parentOrderId)"));
    assertEquals("parentOrderId", update.expressionAttributeNames().get("#parentOrderId"));
  }

  @Test
  void capacityFailureIsPropagatedForAsyncRetry() {
    var failure = cancelled("ProvisionedThroughputExceeded", "None");
    when(ddb.transactWriteItems(any(TransactWriteItemsRequest.class))).thenThrow(failure);
    var adapter = new InventoryReservationTxnRepositoryImplV1(ddb, "reservations", "outbox");
    assertSame(failure, assertThrows(TransactionCanceledException.class,
        () -> adapter.expireAndReleaseInventory(reservation(), NOW)));
  }

  private static InventoryReservation reservation() {
    return InventoryReservation.builder().orderId("independent").productId("product")
        .quantity(1L).orderedSub("buyer").expiresAt(NOW.minusSeconds(1)).build();
  }

  private static TransactionCanceledException cancelled(String first, String second) {
    return TransactionCanceledException.builder().cancellationReasons(
        CancellationReason.builder().code(first).build(),
        CancellationReason.builder().code(second).build()).build();
  }

  private static AttributeValue s(String value) { return AttributeValue.fromS(value); }
  private static AttributeValue n(long value) { return AttributeValue.fromN(Long.toString(value)); }
}
