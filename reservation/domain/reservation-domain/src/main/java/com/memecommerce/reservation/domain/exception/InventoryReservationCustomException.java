package com.memecommerce.reservation.domain.exception;

import com.memecommerce.common.domain.exception.DomainException;

public class InventoryReservationCustomException extends DomainException {
  private final InventoryReservationExceptionCode code;
  public InventoryReservationExceptionCode getCode() {
    return code;
  }

  public InventoryReservationCustomException(InventoryReservationExceptionCode code){
    super(code.getErrorCode(), code.getMessage());
    this.code = code;
  }

  public InventoryReservationCustomException(InventoryReservationExceptionCode code, String customMessage){
    super(code.getErrorCode(), customMessage);
    this.code = code;
  }
}
