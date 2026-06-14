package com.memecommerce.order.infra.repository;

import com.memecommerce.order.domain.OrderAssert;
import com.memecommerce.order.infra.constants.OrderDdbExpressions;
import com.memecommerce.order.infra.constants.OrderDdbSchema;
import com.memecommerce.order.infra.constants.OrderDdbTokens;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.TransactionCanceledException;

final class OrderTxnDdbSupport {
  private OrderTxnDdbSupport() {}

  static AttributeValue s(String value) {
    return AttributeValue.builder().s(value).build();
  }

  static AttributeValue n(long value) {
    return AttributeValue.builder().n(Long.toString(value)).build();
  }

  static String getS(Map<String, AttributeValue> item, String key) {
    if (item == null) return null;
    AttributeValue value = item.get(key);
    return getS(value);
  }

  static String getS(AttributeValue value) {
    return value == null ? null : value.s();
  }

  static String generateOutboxId(String type, String id) {
    return type + OrderDdbSchema.OUTBOX_ID_DELIMITER + id;
  }

  static void validRefundPrefix(String idempotencyKey) {
    OrderAssert.assertRefundingIdempotencyKey(idempotencyKey);
  }

  static boolean isConditionalCheckFailed(String code) {
    return OrderDdbSchema.CANCELLATION_CODE_CONDITIONAL_CHECK_FAILED.equals(code);
  }

  static boolean isIdempotentPutConflict(TransactionCanceledException exception) {
    var reasons = exception.cancellationReasons();
    if (reasons == null || reasons.isEmpty()) {
      return false;
    }
    var reason = reasons.get(0);
    return reason != null && isConditionalCheckFailed(reason.code());
  }
}
