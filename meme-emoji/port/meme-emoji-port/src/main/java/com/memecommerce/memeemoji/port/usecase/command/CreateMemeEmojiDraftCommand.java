package com.memecommerce.memeemoji.port.usecase.command;

import com.memecommerce.common.contract.ValidationAssert;
import java.math.BigDecimal;
import lombok.Builder;
import lombok.Getter;

@Getter
public class CreateMemeEmojiDraftCommand {
  private final String ownerSub;
  private final String memeId;
  private final String emojiId;
  private final String emojiIllustrator;
  private final String name;
  private final String description;
  private final String details;
  private final BigDecimal amount;
  private final BigDecimal price;

  @Builder
  private CreateMemeEmojiDraftCommand(
      String ownerSub,
      String memeId,
      String emojiId,
      String emojiIllustrator,
      String name,
      String description,
      String details,
      BigDecimal amount,
      BigDecimal price) {
    this.ownerSub = ValidationAssert.requireNonBlank("ownerSub", ownerSub);
    this.memeId = ValidationAssert.requireNonBlank("memeId", memeId);
    this.emojiId = ValidationAssert.requireNonBlank("emojiId", emojiId);
    this.emojiIllustrator = ValidationAssert.requireNonBlank("emojiIllustrator", emojiIllustrator);
    this.name = ValidationAssert.requireNonBlank("name", name);
    this.description = ValidationAssert.requireNonBlank("description", description);
    this.details = ValidationAssert.trimToNull(details);
    this.amount = ValidationAssert.requirePositive("amount", amount);
    this.price = ValidationAssert.requirePositive("price", price);
  }

  public static CreateMemeEmojiDraftCommand of(
      String ownerSub,
      String memeId,
      String emojiId,
      String emojiIllustrator,
      String name,
      String description,
      String details,
      BigDecimal amount,
      BigDecimal price) {
    return CreateMemeEmojiDraftCommand.builder()
        .ownerSub(ownerSub)
        .memeId(memeId)
        .emojiId(emojiId)
        .emojiIllustrator(emojiIllustrator)
        .name(name)
        .description(description)
        .details(details)
        .amount(amount)
        .price(price)
        .build();
  }
}
