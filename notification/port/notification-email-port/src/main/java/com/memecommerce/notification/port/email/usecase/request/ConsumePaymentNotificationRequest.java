package com.memecommerce.notification.port.email.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import java.math.BigDecimal;
import lombok.Getter;

@Getter
public final class ConsumePaymentNotificationRequest {
  private final String sourceEventId;
  private final String eventType;
  private final String paymentId;
  private final String orderId;
  private final String sub;
  private final String amount;
  private final String currency;
  private ConsumePaymentNotificationRequest(String eventId, String type, String paymentId,
      String orderId, String sub, String amount, String currency) {
    this.sourceEventId = ValidationAssert.requireNonBlank("sourceEventId", eventId);
    this.eventType = ValidationAssert.requireNonBlank("eventType", type);
    if (!"PAYMENT_CONFIRMED".equals(type) && !"ORDER_REFUND_COMPLETED".equals(type))
      throw new IllegalArgumentException("완료된 결제 또는 환불 이벤트만 처리할 수 있습니다.");
    this.paymentId = ValidationAssert.requireNonBlank("paymentId", paymentId);
    this.orderId = ValidationAssert.requireNonBlank("orderId", orderId);
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    ValidationAssert.requireNonBlank("amount", amount);
    if (new BigDecimal(amount).signum() < 0) throw new IllegalArgumentException("금액은 0 이상이어야 합니다.");
    this.amount = new BigDecimal(amount).toPlainString();
    this.currency = ValidationAssert.requireNonBlank("currency", currency);
  }
  public static ConsumePaymentNotificationRequest of(String eventId, String type, String paymentId,
      String orderId, String sub, String amount, String currency) {
    return new ConsumePaymentNotificationRequest(eventId, type, paymentId, orderId, sub, amount, currency);
  }
  public boolean isRefund() { return "ORDER_REFUND_COMPLETED".equals(eventType); }
}
