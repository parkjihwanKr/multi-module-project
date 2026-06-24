package com.memecommerce.order.port.usecase.txn.command;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.order.domain.OrderAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class PrepareOutboxCommand {

  private final String outboxId;
  private final String orderId;
  private final String idempotencyKey;
  private final String type;
  private final String payloadJson;

  private PrepareOutboxCommand(
      String outboxId, String orderId, String idempotencyKey, String type, String payloadJson) {
    ValidationAssert.requireNonBlank("outboxId", outboxId);
    OrderAssert.requireIdempotencyKey("idempotencyKey", idempotencyKey);
    ValidationAssert.requireNonBlank("type", type);
    ValidationAssert.requireNonBlank("payloadJson", payloadJson);
    this.outboxId = outboxId;
    this.orderId = removePrefixType(orderId);
    this.idempotencyKey = OrderAssert.requireIdempotencyKey("idempotencyKey", idempotencyKey);
    this.type = type;
    this.payloadJson = payloadJson;
  }

  public static PrepareOutboxCommand of(
      String outboxId, String idempotencyKey, String type, String payloadJson) {
    return PrepareOutboxCommand.builder()
        .outboxId(outboxId)
        .orderId(removePrefixType(outboxId))
        .idempotencyKey(idempotencyKey)
        .type(type)
        .payloadJson(payloadJson)
        .build();
  }

  private static String removePrefixType(String outboxId) {
    int p = outboxId.indexOf('#');
    if (p < 0 || p == outboxId.length() - 1) {
      throw new IllegalArgumentException(
          "invalid outboxId format. expected {TYPE}#{orderId}: " + outboxId);
    }
    return outboxId.substring(p + 1);
  }
}
