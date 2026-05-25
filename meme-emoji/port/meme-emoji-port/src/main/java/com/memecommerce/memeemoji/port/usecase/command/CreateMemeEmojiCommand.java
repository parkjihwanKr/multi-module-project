package com.memecommerce.memeemoji.port.usecase.command;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiImageRef;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPackStatus;
import com.memecommerce.memeemoji.port.usecase.support.MemeEmojiAssert;
import com.memecommerce.memeemoji.port.usecase.support.MemeEmojiSupport;
import java.math.BigDecimal;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class CreateMemeEmojiCommand {

  private final String id;
  private final String emojiIllustrator;
  private final MemeEmojiPackStatus fromStatus;
  private final BigDecimal fee;
  private final List<MemeEmojiImageRef> memeEmojiImageRefs;

  @Builder
  private CreateMemeEmojiCommand(
      String id, String emojiIllustrator, MemeEmojiPackStatus fromStatus,
      BigDecimal fee, List<MemeEmojiImageRef> memeEmojiImageRefs) {
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.emojiIllustrator = ValidationAssert.requireNonBlank("emojiIllustrator", emojiIllustrator);
    this.fromStatus = ValidationAssert.requireNonNull("fromStatus", fromStatus);
    this.fee = ValidationAssert.requireNonNegative("fee", fee);
    this.memeEmojiImageRefs = MemeEmojiAssert.requireMemeEmojiImageRefs(memeEmojiImageRefs);
  }

  public static CreateMemeEmojiCommand of(
      String id,
      String emojiIllustrator,
      MemeEmojiPackStatus fromStatus,
      BigDecimal fee,
      List<MemeEmojiImageRef> memeEmojiImageRefs) {
    return CreateMemeEmojiCommand.builder()
        .id(id)
        .emojiIllustrator(emojiIllustrator)
        .fromStatus(fromStatus)
        .fee(MemeEmojiSupport.calculateDefaultFee(fee))
        .memeEmojiImageRefs(memeEmojiImageRefs)
        .build();
  }
}
