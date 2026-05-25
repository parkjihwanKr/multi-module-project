package com.memecommerce.memeemoji.usecase.command;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiApprovalActor;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiImageRef;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiReason;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiStatus;
import com.memecommerce.memeemoji.usecase.support.MemeEmojiAssert;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class RejectMemeEmojiFinalCommand {
  private final String id;
  private final MemeEmojiApprovalActor actor;
  private final MemeEmojiStatus fromStatus;
  private final MemeEmojiReason reason;
  private final List<MemeEmojiImageRef> memeEmojiImageRefs;

  @Builder
  private RejectMemeEmojiFinalCommand(
      String id,
      MemeEmojiApprovalActor actor,
      MemeEmojiStatus fromStatus,
      MemeEmojiReason reason,
      List<MemeEmojiImageRef> memeEmojiImageRefs) {
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.actor = ValidationAssert.requireNonNull("actor", actor);
    this.fromStatus = ValidationAssert.requireNonNull("fromStatus", fromStatus);
    this.reason = ValidationAssert.requireNonNull("reason", reason);
    this.memeEmojiImageRefs = MemeEmojiAssert.requireMemeEmojiImageRefs(memeEmojiImageRefs);
  }

  public static RejectMemeEmojiFinalCommand of(
      String id,
      MemeEmojiApprovalActor actor,
      MemeEmojiStatus fromStatus,
      MemeEmojiReason reason,
      List<MemeEmojiImageRef> memeEmojiImageRefs) {
    return RejectMemeEmojiFinalCommand.builder()
        .id(id)
        .actor(actor)
        .fromStatus(fromStatus)
        .reason(reason)
        .memeEmojiImageRefs(memeEmojiImageRefs)
        .build();
  }

}
