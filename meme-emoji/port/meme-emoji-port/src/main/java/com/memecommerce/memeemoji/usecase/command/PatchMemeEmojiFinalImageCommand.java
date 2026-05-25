package com.memecommerce.memeemoji.usecase.command;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiImageRef;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiReason;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiStatus;
import com.memecommerce.memeemoji.usecase.support.MemeEmojiAssert;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class PatchMemeEmojiFinalImageCommand {
  private final String id;
  private final MemeEmojiStatus fromStatus;
  private final MemeEmojiStatus toStatus;
  private final MemeEmojiReason reason;
  private final boolean finalRejected;
  private final List<MemeEmojiImageRef> memeEmojiImageRefs;

  @Builder
  private PatchMemeEmojiFinalImageCommand(
      String id,
      MemeEmojiStatus fromStatus,
      MemeEmojiStatus toStatus,
      MemeEmojiReason reason,
      Boolean finalRejected,
      List<MemeEmojiImageRef> memeEmojiImageRefs) {
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.fromStatus = ValidationAssert.requireNonNull("fromStatus", fromStatus);
    this.toStatus = ValidationAssert.requireNonNull("toStatus", toStatus);
    this.reason = reason;
    this.finalRejected = ValidationAssert.requireNonNull("finalRejected", finalRejected);
    this.memeEmojiImageRefs = MemeEmojiAssert.requireMemeEmojiImageRefs(memeEmojiImageRefs);
  }

  public static PatchMemeEmojiFinalImageCommand of(
      String id,
      MemeEmojiStatus fromStatus,
      MemeEmojiStatus toStatus,
      MemeEmojiReason reason,
      Boolean finalRejected,
      List<MemeEmojiImageRef> memeEmojiImageRefs) {
    return PatchMemeEmojiFinalImageCommand.builder()
        .id(id)
        .fromStatus(fromStatus)
        .toStatus(toStatus)
        .reason(reason)
        .finalRejected(finalRejected)
        .memeEmojiImageRefs(memeEmojiImageRefs)
        .build();
  }

}
