package com.memecommerce.payment.infra.validator;

import com.memecommerce.payment.domain.exception.PaymentCustomException;
import com.memecommerce.payment.domain.exception.PaymentExceptionCode;
import com.memecommerce.payment.domain.entity.Payment;
import com.memecommerce.payment.domain.entity.PaymentItemTargetType;
import com.memecommerce.payment.port.usecase.command.RefundPaymentTxnCommand;
import java.time.Instant;

public class PaymentValidator {

  public void validCreate(Payment payment) {
    if (payment == null)
      throw new PaymentCustomException(PaymentExceptionCode.REQUIRED_OBJECT);
    if (payment.getId() == null || payment.getId().isBlank()) {
      throw new PaymentCustomException(PaymentExceptionCode.NOT_FOUND);
    }
  }

  public void validConfirmSync(Payment payment) {
    if (payment == null) {
      throw new PaymentCustomException(PaymentExceptionCode.REQUIRED_OBJECT);
    }
    validRequiredField("payment.id", payment.getId());
    validRequiredField("payment.paymentKeyId", payment.getPaymentKeyId());
    if (payment.getAmount() == null) {
      throw new PaymentCustomException(PaymentExceptionCode.REQUIRED_FIELDS, "payment.amount");
    }
  }

  public void validConfirmAsync(String orderId, String outboxId) {
    validRequiredField("orderId", orderId);
    validRequiredField("outboxId", outboxId);
  }

  public void validGetPaymentWithVerById(String orderId) {
    validRequiredField("orderId", orderId);
  }

  public void validGetPaymentWithVerByTarget(PaymentItemTargetType targetType, String targetId) {
    if (targetType == null) {
      throw new PaymentCustomException(PaymentExceptionCode.REQUIRED_FIELDS, "targetType");
    }
    validRequiredField("targetId", targetId);
  }

  public void validGetByIdentityId(String orderId, String paymentIntentKey) {
    validRequiredField("orderId", orderId);
    validRequiredField("paymentIntentKey", paymentIntentKey);
  }

  public void validRefund(RefundPaymentTxnCommand command) {
    if (command == null) {
      throw new PaymentCustomException(PaymentExceptionCode.REQUIRED_OBJECT);
    }
    validRequiredField("orderId", command.getOrderId());
    validRequiredField("idempotencyKey", command.getIdempotencyKey());
    validRequiredField("cancelStatus", command.getCancelStatus());
    validRequiredField("cancelReason", command.getCancelReason());
    if (command.getNow() == null) {
      throw new PaymentCustomException(PaymentExceptionCode.REQUIRED_FIELDS, "now");
    }
    if (command.getCanceledAt() == null) {
      throw new PaymentCustomException(PaymentExceptionCode.REQUIRED_FIELDS, "canceledAt");
    }
    if (command.getCancelAmount() == null || command.getCancelAmount() <= 0L) {
      throw new PaymentCustomException(PaymentExceptionCode.REQUIRED_FIELDS, "cancelAmount");
    }
    if (command.getExpectedVer() == null) {
      throw new PaymentCustomException(PaymentExceptionCode.REQUIRED_FIELDS, "expectedVer");
    }
  }

  public void validMarkRefunding(String id, Instant now) {
    if (id == null || id.isBlank()) {
      throw new PaymentCustomException(PaymentExceptionCode.NOT_FOUND);
    }
    if (now == null) {
      throw new PaymentCustomException(PaymentExceptionCode.REQUIRED_FIELDS, "now");
    }
  }

  private void validRequiredField(String fieldName, String value) {
    if (value == null || value.isBlank()) {
      throw new PaymentCustomException(PaymentExceptionCode.REQUIRED_FIELDS, fieldName);
    }
  }
}
