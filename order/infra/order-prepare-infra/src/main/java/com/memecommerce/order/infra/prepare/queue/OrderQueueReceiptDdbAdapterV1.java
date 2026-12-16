package com.memecommerce.order.infra.prepare.queue;

import com.memecommerce.order.contract.queue.QueuedEmojiItemOrderStatus;
import com.memecommerce.order.infra.prepare.mapper.OrderQueueReceiptDdbRequestMapper;
import java.util.Map;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.*;

/** 접수 상태의 조회와 조건부 저장을 담당한다. 메시지 전송·재시도 service를 알지 않는다. */
public final class OrderQueueReceiptDdbAdapterV1 {
  private final DynamoDbClient ddb;
  private final String table;
  public OrderQueueReceiptDdbAdapterV1(DynamoDbClient ddb, String table) {
    this.ddb = ddb;
    this.table = table;
  }
  public void create(
      String requestId,
      String sub,
      String itemKey,
      String fingerprint,
      long ttl,
      Put retryPut) {
    var receipt = OrderQueueReceiptDdbRequestMapper.buildCreatePut(
        this.table,
        requestId,
        sub,
        itemKey,
        fingerprint,
        ttl);
    ddb.transactWriteItems(OrderQueueReceiptDdbRequestMapper.buildCreateTransactWriteItems(
        receipt,
        retryPut));
  }
  public Map<String, AttributeValue> get(String id) {
    return ddb.getItem(OrderQueueReceiptDdbRequestMapper.buildGetGetItem(this.table, id)).item();
  }
  public Optional<QueuedEmojiItemOrderStatus> getEmojiItemStatus(String id, String orderedSub) {
    var saved = get(id);
    if (saved.isEmpty() || !orderedSub.equals(value(saved, "orderedSub"))) {
      return Optional.empty();
    }
    return Optional.of(status(saved));
  }

  static QueuedEmojiItemOrderStatus status(Map<String, AttributeValue> item) {
    return new QueuedEmojiItemOrderStatus(value(item, "requestId"), value(item, "status"),
        value(item, "orderId"), value(item, "errorCode"));
  }
  static String value(Map<String, AttributeValue> item, String name) {
    return item.containsKey(name) ? item.get(name).s() : null;
  }

  public void queued(String id) {
    try {
      ddb.updateItem(OrderQueueReceiptDdbRequestMapper.buildQueuedUpdateItem(this.table, id));
    } catch (ConditionalCheckFailedException completed) {
      // 먼저 완료된 소비자의 결과를 유지한다.
    }
  }
  public void result(String id, String sub, String next, String field, String value) {
    ddb.updateItem(OrderQueueReceiptDdbRequestMapper.buildResultUpdateItem(
        this.table,
        id,
        next,
        field,
        sub,
        value));
  }

}
