package com.memecommerce.memeemoji.usecase.command;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiStatus;
import java.math.BigDecimal;
import lombok.Builder;
import lombok.Getter;

@Getter
public class CreateMemeEmojiCommand {

  private final String id;
  private final String ownerSub;
  private final MemeEmojiStatus fromStatus;
  private final BigDecimal fee;

  @Builder
  private CreateMemeEmojiCommand(
      String id, String ownerSub, MemeEmojiStatus fromStatus, BigDecimal fee) {
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.ownerSub = ValidationAssert.requireNonBlank("ownerSub", ownerSub);
    this.fromStatus = ValidationAssert.requireNonNull("fromStatus", fromStatus);
    this.fee = ValidationAssert.requireNonNegative("fee", fee);
  }

  public static CreateMemeEmojiCommand of(
      String id, String ownerSub, MemeEmojiStatus fromStatus, BigDecimal fee) {
    return CreateMemeEmojiCommand.builder()
        .id(id)
        .ownerSub(ownerSub)
        .fromStatus(fromStatus)
        .fee(fee)
        .build();
  }
}
