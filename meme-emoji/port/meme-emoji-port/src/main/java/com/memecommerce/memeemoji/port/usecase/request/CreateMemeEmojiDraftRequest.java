package com.memecommerce.memeemoji.port.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import java.math.BigDecimal;
import lombok.Builder;
import lombok.Getter;

@Getter
public class CreateMemeEmojiDraftRequest {
  private final String sub;
  private final String memeId;
  private final String emojiId;
  private final String name;
  private final String description;
  private final String details;
  private final BigDecimal amount;
  private final BigDecimal price;

  @Builder
  private CreateMemeEmojiDraftRequest(
      String sub, String memeId, String emojiId, String name, String description, String details,
      BigDecimal amount, BigDecimal price) {
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.memeId = ValidationAssert.requireNonBlank("memeId", memeId);
    this.emojiId = ValidationAssert.requireNonBlank("emojiId", emojiId);
    this.name = ValidationAssert.requireNonBlank("name", name);
    this.description = ValidationAssert.requireNonBlank("description", description);
    this.details = ValidationAssert.trimToNull(details);
    this.amount = ValidationAssert.requirePositive("amount", amount);
    this.price = ValidationAssert.requirePositive("price", price);
  }

  public static CreateMemeEmojiDraftRequest of(
      String sub, String memeId, String emojiId, String name, String description, String details,
      BigDecimal amount, BigDecimal price) {
    return CreateMemeEmojiDraftRequest.builder()
        .sub(sub)
        .memeId(memeId)
        .emojiId(emojiId)
        .name(name)
        .description(description)
        .details(details)
        .amount(amount)
        .price(price)
        .build();
  }
}
