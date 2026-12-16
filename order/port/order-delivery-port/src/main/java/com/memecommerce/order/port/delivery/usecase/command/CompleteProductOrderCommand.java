package com.memecommerce.order.port.delivery.usecase.command;

import com.memecommerce.common.contract.ValidationAssert;
import java.time.Instant;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class CompleteProductOrderCommand {
  private final String orderId;
  private final String idempotencyKey;
  private final String carrierCode;
  private final String trackingNumber;
  private final String providerEventId;
  private final Instant occurredAt;

  @Builder
  private CompleteProductOrderCommand(
      String orderId,
      String idempotencyKey,
      String carrierCode,
      String trackingNumber,
      String providerEventId,
      Instant occurredAt) {
    this.orderId = ValidationAssert.requireNonBlank("orderId", orderId);
    this.idempotencyKey = ValidationAssert.requireNonBlank("idempotencyKey", idempotencyKey);
    this.carrierCode = ValidationAssert.requireNonBlank("carrierCode", carrierCode);
    this.trackingNumber = ValidationAssert.requireNonBlank("trackingNumber", trackingNumber);
    this.providerEventId = ValidationAssert.requireNonBlank("providerEventId", providerEventId);
    this.occurredAt = ValidationAssert.requireNonNull("occurredAt", occurredAt);
  }

  public static CompleteProductOrderCommand of(
      String orderId,
      String idempotencyKey,
      String carrierCode,
      String trackingNumber,
      String providerEventId,
      Instant occurredAt) {
    return CompleteProductOrderCommand.builder()
        .orderId(orderId)
        .idempotencyKey(idempotencyKey)
        .carrierCode(carrierCode)
        .trackingNumber(trackingNumber)
        .providerEventId(providerEventId)
        .occurredAt(occurredAt)
        .build();
  }
}
