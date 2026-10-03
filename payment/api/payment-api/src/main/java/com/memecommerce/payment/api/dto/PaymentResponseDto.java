package com.memecommerce.payment.api.dto;

import com.memecommerce.payment.contract.usecase.response.ConfirmTargetPaymentResponse;
import lombok.Getter;

public final class PaymentResponseDto {
  private PaymentResponseDto() {}

  @Getter
  public static final class ConfirmDto {
    private final String paymentId;
    private final String targetType;
    private final String targetId;
    private final String targetItemId;
    private final String idempotencyKey;
    private final Long amount;
    private final String currency;
    private final String provider;
    private final String providerStatus;
    private final String paymentMethod;
    private final String approvedAt;
    private final String paymentStatus;

    private ConfirmDto(ConfirmTargetPaymentResponse response) {
      this.paymentId = response.getPaymentId();
      this.targetType = response.getTargetType();
      this.targetId = response.getTargetId();
      this.targetItemId = response.getTargetItemId();
      this.idempotencyKey = response.getIdempotencyKey();
      this.amount = response.getAmount() == null ? null : response.getAmount().longValueExact();
      this.currency = response.getCurrency();
      this.provider = response.getProvider();
      this.providerStatus = response.getProviderStatus();
      this.paymentMethod = response.getPaymentMethod();
      this.approvedAt = response.getApprovedAt();
      this.paymentStatus = response.getPaymentStatus();
    }

    public static ConfirmDto from(ConfirmTargetPaymentResponse response) {
      return new ConfirmDto(response);
    }
  }
}
