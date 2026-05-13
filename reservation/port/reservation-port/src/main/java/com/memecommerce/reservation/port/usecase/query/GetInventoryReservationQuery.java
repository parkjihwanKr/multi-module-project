package com.memecommerce.reservation.port.usecase.query;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.reservation.domain.exception.InventoryReservationCustomException;
import com.memecommerce.reservation.domain.exception.InventoryReservationExceptionCode;
import lombok.Builder;
import lombok.Getter;

@Getter
public class GetInventoryReservationQuery {

  private final String orderId;
  private final Long reservedQty;

  @Builder
  private GetInventoryReservationQuery(String orderId, Long reservedQty){
    this.orderId = ValidationAssert.requireNonNull("orderId", orderId);
    if (reservedQty <= 0)
      throw new InventoryReservationCustomException(
          InventoryReservationExceptionCode.RESERVED_QTY_IS_POSITIVE);
    this.reservedQty = reservedQty;
  }

  // InventoryReservation의 파티션 키 = orderId
  public static GetInventoryReservationQuery of(String orderId, Long reservedQty){
    return GetInventoryReservationQuery.builder()
        .orderId(orderId)
        .reservedQty(reservedQty)
        .build();
  }
}
