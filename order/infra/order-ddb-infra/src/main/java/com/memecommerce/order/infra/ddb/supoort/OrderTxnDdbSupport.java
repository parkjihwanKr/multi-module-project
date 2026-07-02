package com.memecommerce.order.infra.ddb.supoort;

import com.memecommerce.order.domain.OrderAssert;
import com.memecommerce.order.infra.ddb.schema.OrderDdbSchema;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.TransactionCanceledException;

public final class OrderTxnDdbSupport {
  private OrderTxnDdbSupport() {}

  public static AttributeValue s(String value) {
    return AttributeValue.builder().s(value).build();
  }

  public static AttributeValue n(long value) {
    return AttributeValue.builder().n(Long.toString(value)).build();
  }

  public static String getS(Map<String, AttributeValue> item, String key) {
    if (item == null) return null;
    AttributeValue value = item.get(key);
    return getS(value);
  }

  public static String getS(AttributeValue value) {
    return value == null ? null : value.s();
  }

  public static String generateOutboxId(String type, String id) {
    return type + OrderDdbSchema.OUTBOX_ID_DELIMITER + id;
  }

  public static void validRefundPrefix(String idempotencyKey) {
    OrderAssert.assertRefundingIdempotencyKey(idempotencyKey);
  }

  public static boolean isConditionalCheckFailed(String code) {
    return OrderDdbSchema.CANCELLATION_CODE_CONDITIONAL_CHECK_FAILED.equals(code);
  }

  public static boolean isIdempotentPutConflict(TransactionCanceledException exception) {
    var reasons = exception.cancellationReasons();
    if (reasons == null || reasons.isEmpty()) {
      return false;
    }
    var reason = reasons.get(0);
    return reason != null && isConditionalCheckFailed(reason.code());
  }
}
