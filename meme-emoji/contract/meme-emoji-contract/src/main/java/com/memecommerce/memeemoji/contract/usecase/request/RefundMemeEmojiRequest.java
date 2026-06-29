package com.memecommerce.memeemoji.contract.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class RefundMemeEmojiRequest {
  private final String id;
  private final String sub;
  private final String refundReasonCode;
  private final String idempotencyKey;
  private final String reason;

  @Builder
  private RefundMemeEmojiRequest(
      String id, String sub, String refundReasonCode, String idempotencyKey, String reason) {
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.refundReasonCode = refundReasonCode;
    this.idempotencyKey = ValidationAssert.requireNonBlank("idempotencyKey", idempotencyKey);
    this.reason = reason;
  }

  public static RefundMemeEmojiRequest of(
      String id, String sub, String reasonCode, String idempotencyKey, String reason) {
    return RefundMemeEmojiRequest.builder()
        .id(id)
        .sub(sub)
        .refundReasonCode(reasonCode)
        .idempotencyKey(idempotencyKey)
        .reason(reason)
        .build();
  }
}
