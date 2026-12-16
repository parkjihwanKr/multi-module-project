package com.memecommerce.emoji.port.usecase.request;

import lombok.Builder;
import lombok.Getter;

@Getter
public class RefundEmojiPackRequest {
  private final String id;
  private final String sub;
  private final String idempotencyKey;
  private final String reasonCode;
  private final String reason;

  @Builder
  public RefundEmojiPackRequest(String id, String sub, String idempotencyKey, String reasonCode,
      String reason) {
    this.id = id;
    this.sub = sub;
    this.idempotencyKey = idempotencyKey;
    this.reasonCode = reasonCode;
    this.reason = reason;
  }

  public static RefundEmojiPackRequest of(
      String id, String sub, String idempotencyKey, String reasonCode, String reason) {
    return RefundEmojiPackRequest.builder()
        .id(id)
        .sub(sub)
        .idempotencyKey(idempotencyKey)
        .reasonCode(reasonCode)
        .reason(reason)
        .build();
  }
}
