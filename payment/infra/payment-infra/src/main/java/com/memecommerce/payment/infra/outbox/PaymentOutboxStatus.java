package com.memecommerce.payment.infra.outbox;

import static com.memecommerce.payment.port.usecase.query.status.PaymentOutboxStatusPort.PENDING;

import com.memecommerce.payment.domain.exception.PaymentCustomException;
import com.memecommerce.payment.domain.exception.PaymentExceptionCode;
import com.memecommerce.payment.port.usecase.query.status.PaymentOutboxStatusPort;
import java.util.Set;
import lombok.Getter;

public enum PaymentOutboxStatus {
  PENDING("PENDING"),
  PROCESSING("PROCESSING"),
  DONE("DONE"),
  FAILED("FAILED"),
  PROCESSED("PROCESSED"); // 기존 호환 필요하면 유지(없애도 됨)

  @Getter
  private final String code;

  PaymentOutboxStatus(String code) {
    this.code = code;
  }

  public static PaymentOutboxStatusPort transitToPort(PaymentOutboxStatus s){
    Set<PaymentOutboxStatusPort> paymentOutboxStatusSet
        = Set.of(PaymentOutboxStatusPort.PENDING,
        PaymentOutboxStatusPort.DONE, PaymentOutboxStatusPort.FAILED,
        PaymentOutboxStatusPort.PROCESSED, PaymentOutboxStatusPort.PROCESSING);
    for (PaymentOutboxStatusPort status : paymentOutboxStatusSet){
      if(status.getCode().equals(s.getCode()))
        return status;
    }
    throw new PaymentCustomException(PaymentExceptionCode.NOT_EXIST_STATUS);
  }

  public static PaymentOutboxStatus toInfraStatus(PaymentOutboxStatusPort s) {
    if (s == null) return null;
    return switch (s) {
      case PENDING -> PaymentOutboxStatus.PENDING;
      case PROCESSED -> PaymentOutboxStatus.PROCESSED;
      case PROCESSING -> PaymentOutboxStatus.PROCESSING;
      case DONE -> PaymentOutboxStatus.DONE;
      case FAILED -> PaymentOutboxStatus.FAILED;
      default -> throw new PaymentCustomException(PaymentExceptionCode.NOT_EXIST_STATUS);
    };
  }
}
