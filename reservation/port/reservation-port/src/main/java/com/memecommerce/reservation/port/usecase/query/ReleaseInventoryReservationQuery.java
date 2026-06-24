package com.memecommerce.reservation.port.usecase.query;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class ReleaseInventoryReservationQuery {
  private final String orderId;
  private final String idempotencyKey;

  @Builder
  private ReleaseInventoryReservationQuery(
      String orderId, String idempotencyKey){
    ValidationAssert.requireNonBlank("orderId", orderId);
    ValidationAssert.requireNonBlank("idempotencyKey", idempotencyKey);
    this.orderId = orderId;
    this.idempotencyKey = idempotencyKey;
  }

  public static ReleaseInventoryReservationQuery of(
      String orderId, String idempotencyKey){
    return ReleaseInventoryReservationQuery.builder()
        .orderId(orderId)
        .idempotencyKey(idempotencyKey)
        .build();
  }
}
