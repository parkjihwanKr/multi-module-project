package com.memecommerce.reservation.domain.exception;

import com.memecommerce.common.error.exception.BusinessException;

public class InventoryReservationCustomException extends BusinessException {
  private final InventoryReservationExceptionCode code;
  public InventoryReservationExceptionCode getCode() {
    return code;
  }

  public InventoryReservationCustomException(InventoryReservationExceptionCode code){
    super(code.getErrorCode(), code.getMessage(), code.getHttpStatus());
    this.code = code;
  }

  public InventoryReservationCustomException(InventoryReservationExceptionCode code, String customMessage){
    super(code.getErrorCode(), customMessage, code.getHttpStatus());
    this.code = code;
  }
}

