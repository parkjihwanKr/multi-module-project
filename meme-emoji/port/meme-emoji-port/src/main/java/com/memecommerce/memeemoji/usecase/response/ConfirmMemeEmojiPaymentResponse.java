package com.memecommerce.memeemoji.usecase.response;

import com.memecommerce.memeemoji.domain.entity.MemeEmoji;
import java.math.BigDecimal;
import lombok.Builder;
import lombok.Getter;

@Getter
public class ConfirmMemeEmojiPaymentResponse {
  private final String id;
  private final String status;
  private final BigDecimal amount;
  private final BigDecimal price;
  private final BigDecimal fee;

  @Builder
  private ConfirmMemeEmojiPaymentResponse(
      String id, String status, BigDecimal amount, BigDecimal price, BigDecimal fee) {
    this.id = id;
    this.status = status;
    this.amount = amount;
    this.price = price;
    this.fee = fee;
  }

  public static ConfirmMemeEmojiPaymentResponse from(MemeEmoji memeEmoji) {
    return ConfirmMemeEmojiPaymentResponse.builder()
        .id(memeEmoji.getId())
        .status(memeEmoji.getStatus() == null ? null : memeEmoji.getStatus().getCode())
        .amount(memeEmoji.getAmount())
        .price(memeEmoji.getPrice())
        .fee(memeEmoji.getFee())
        .build();
  }
}
