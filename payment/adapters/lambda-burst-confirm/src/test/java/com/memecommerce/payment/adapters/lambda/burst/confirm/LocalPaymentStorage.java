package com.memecommerce.payment.adapters.lambda.burst.confirm;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.amazonaws.services.lambda.runtime.events.SQSEvent;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.*;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.*;

/** SDK 경계의 테스트 대역. 이 테스트에서 사용하는 조건부 갱신과 원자적 저장만 지원한다. */
final class LocalPaymentStorage {
  final DynamoDbClient ddb = mock(DynamoDbClient.class);
  final SqsClient sqs = mock(SqsClient.class);
  final Map<String, Map<String, Map<String, AttributeValue>>> tables = new ConcurrentHashMap<>();
  final List<SQSEvent.SQSMessage> messages = Collections.synchronizedList(new ArrayList<>());
  final AtomicBoolean failNextWrite = new AtomicBoolean();
  final AtomicBoolean failNextPublish = new AtomicBoolean();
  int syncCommits, asyncCommits;

  LocalPaymentStorage() {
    tables.put("payments", new ConcurrentHashMap<>());
    tables.put("payment-outbox", new ConcurrentHashMap<>());
    when(ddb.getItem(any(GetItemRequest.class))).thenAnswer(i -> get(i.getArgument(0)));
    when(ddb.getItem(org.mockito.ArgumentMatchers.<Consumer<GetItemRequest.Builder>>any()))
        .thenAnswer(i -> {
          var builder = GetItemRequest.builder();
          i.<Consumer<GetItemRequest.Builder>>getArgument(0).accept(builder);
          return get(builder.build());
        });
    when(ddb.transactWriteItems(any(TransactWriteItemsRequest.class)))
        .thenAnswer(i -> commit(i.getArgument(0)));
    when(ddb.updateItem(any(UpdateItemRequest.class))).thenAnswer(i -> update(i.getArgument(0)));
    when(sqs.sendMessage(any(SendMessageRequest.class))).thenAnswer(i -> {
      if (failNextPublish.getAndSet(false)) throw SqsException.builder().message("일시적인 SQS 장애").build();
      SendMessageRequest request = i.getArgument(0);
      assertNull(request.messageGroupId());
      var message = new SQSEvent.SQSMessage();
      message.setMessageId(UUID.randomUUID().toString());
      message.setBody(request.messageBody());
      messages.add(message);
      return SendMessageResponse.builder().messageId(message.getMessageId()).build();
    });
  }

  private synchronized GetItemResponse get(GetItemRequest request) {
    var row = tables.get(request.tableName()).get(request.key().get("id").s());
    return GetItemResponse.builder().item(row == null ? Map.of() : new HashMap<>(row)).build();
  }

  private synchronized TransactWriteItemsResponse commit(TransactWriteItemsRequest request) {
    if (failNextWrite.getAndSet(false)) throw new IllegalStateException("일시적인 DDB 장애");
    // 1) 전체 조건을 먼저 확인하여 부분 저장을 방지한다.
    for (var item : request.transactItems()) {
      if (item.put() != null) {
        var put = item.put();
        assertTrue(put.conditionExpression().contains("attribute_not_exists"));
        if (tables.get(put.tableName()).containsKey(put.item().get("id").s()))
          throw TransactionCanceledException.builder().build();
      } else if (item.update() != null) {
        var update = item.update();
        var row = tables.get(update.tableName()).get(update.key().get("id").s());
        var values = update.expressionAttributeValues();
        assertEquals("payments", update.tableName());
        assertTrue(update.conditionExpression().contains(":pending"));
        if (row == null || !(row.get("status").equals(values.get(":pending"))
            || row.get("status").equals(values.get(":succeeded"))))
          throw TransactionCanceledException.builder().build();
      } else fail("지원하지 않는 트랜잭션 연산");
    }
    // 2) 조건을 만족한 트랜잭션만 저장한다.
    for (var item : request.transactItems()) {
      if (item.put() != null) {
        var put = item.put();
        tables.get(put.tableName()).put(put.item().get("id").s(), new HashMap<>(put.item()));
      } else {
        var update = item.update();
        var row = tables.get(update.tableName()).get(update.key().get("id").s());
        apply(row, update.expressionAttributeValues(), ":next");
      }
    }
    if (request.transactItems().get(0).put() != null) syncCommits++;
    else asyncCommits++;
    return TransactWriteItemsResponse.builder().build();
  }

  private synchronized UpdateItemResponse update(UpdateItemRequest request) {
    assertEquals("payment-outbox", request.tableName());
    var row = tables.get(request.tableName()).get(request.key().get("id").s());
    var values = request.expressionAttributeValues();
    assertTrue(request.conditionExpression().contains(":expectedVer"));
    if (row == null || !row.get("status").equals(values.get(":expected"))
        || !row.get("ver").equals(values.get(":expectedVer")))
      throw ConditionalCheckFailedException.builder().build();
    apply(row, values, ":toStatus");
    return UpdateItemResponse.builder().attributes(new HashMap<>(row)).build();
  }

  private void apply(Map<String, AttributeValue> row, Map<String, AttributeValue> values, String status) {
    row.put("status", values.get(status));
    row.put("updatedAt", values.get(":now"));
    row.put("ver", AttributeValue.fromN(Long.toString(Long.parseLong(row.get("ver").n()) + 1)));
  }

  Map<String, Map<String, AttributeValue>> payments() { return tables.get("payments"); }
  Map<String, Map<String, AttributeValue>> outboxes() { return tables.get("payment-outbox"); }
}
