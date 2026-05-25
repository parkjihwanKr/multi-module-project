package com.memecommerce.memeemoji.usecase.command;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiApprovalActor;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiImageRef;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiStatus;
import com.memecommerce.memeemoji.usecase.support.MemeEmojiAssert;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class ApproveMemeEmojiFinalCommand {
  private final String id;
  private final MemeEmojiApprovalActor actor;
  private final MemeEmojiStatus fromStatus;
  private final MemeEmojiStatus toStatus;
  private final List<MemeEmojiImageRef> memeEmojiImageRefs;

  @Builder
  private ApproveMemeEmojiFinalCommand(
      String id,
      MemeEmojiApprovalActor actor,
      MemeEmojiStatus fromStatus,
      MemeEmojiStatus toStatus,
      List<MemeEmojiImageRef> memeEmojiImageRefs) {
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.actor = ValidationAssert.requireNonNull("actor", actor);
    this.fromStatus = ValidationAssert.requireNonNull("fromStatus", fromStatus);
    this.toStatus = ValidationAssert.requireNonNull("toStatus", toStatus);
    this.memeEmojiImageRefs = MemeEmojiAssert.requireMemeEmojiImageRefs(memeEmojiImageRefs);
  }

  public static ApproveMemeEmojiFinalCommand of(
      String id,
      MemeEmojiApprovalActor actor,
      MemeEmojiStatus fromStatus,
      MemeEmojiStatus toStatus,
      List<MemeEmojiImageRef> memeEmojiImageRefs) {
    return ApproveMemeEmojiFinalCommand.builder()
        .id(id)
        .actor(actor)
        .fromStatus(fromStatus)
        .toStatus(toStatus)
        .memeEmojiImageRefs(memeEmojiImageRefs)
        .build();
  }

}
