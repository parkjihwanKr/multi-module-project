package com.memecommerce.memeemoji.port.usecase.response;

import com.memecommerce.memeemoji.domain.entity.MemeEmojiPack;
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

  public static ConfirmMemeEmojiPaymentResponse from(MemeEmojiPack memeEmojiPack) {
    return ConfirmMemeEmojiPaymentResponse.builder()
        .id(memeEmojiPack.getId())
        .status(memeEmojiPack.getStatus() == null ? null : memeEmojiPack.getStatus().getCode())
        .amount(memeEmojiPack.getAmount())
        .price(memeEmojiPack.getPrice())
        .fee(memeEmojiPack.getFee())
        .build();
  }
}
