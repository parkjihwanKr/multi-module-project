package com.memecommerce.reservation.port.usecase.query;

import com.memecommerce.common.domain.DomainAssert;
import com.memecommerce.reservation.domain.exception.InventoryReservationCustomException;
import com.memecommerce.reservation.domain.exception.InventoryReservationExceptionCode;
import lombok.Builder;
import lombok.Getter;

@Getter
public class GetInventoryReservationQuery {

  private final String id;
  private final Long reservedQty;

  @Builder
  private GetInventoryReservationQuery(String id, Long reservedQty){
    DomainAssert.requireNonNull("id", id);
    if (reservedQty <= 0)
      throw new InventoryReservationCustomException(
          InventoryReservationExceptionCode.RESERVED_QTY_IS_POSITIVE);
    this.id = id;
    this.reservedQty = reservedQty;
  }

  // InventoryReservation의 파티션 키 = orderId
  public static GetInventoryReservationQuery of(String orderId, Long reservedQty){
    return GetInventoryReservationQuery.builder()
        .id(orderId)
        .reservedQty(reservedQty)
        .build();
  }
}
