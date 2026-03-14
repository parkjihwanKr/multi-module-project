package com.memecommerce.reservation.port.usecase.query;

import com.memecommerce.common.domain.DomainAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class ReleaseInventoryReservationQuery {
  private final String orderId;
  private final String idempotencyKey;

  @Builder
  private ReleaseInventoryReservationQuery(
      String orderId, String idempotencyKey){
    DomainAssert.requireNonBlank("orderId", orderId);
    DomainAssert.requireNonBlank("idempotencyKey", idempotencyKey);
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
