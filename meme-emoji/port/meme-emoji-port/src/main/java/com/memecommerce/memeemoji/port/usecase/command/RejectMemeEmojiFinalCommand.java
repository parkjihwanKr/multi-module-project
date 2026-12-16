package com.memecommerce.memeemoji.port.usecase.command;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiApprovalActor;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiImageRef;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPackCommissionRejectReason;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPackStatus;
import com.memecommerce.memeemoji.port.usecase.support.MemeEmojiAssert;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class RejectMemeEmojiFinalCommand {
  private final String id;
  private final MemeEmojiApprovalActor actor;
  private final MemeEmojiPackStatus fromStatus;
  private final MemeEmojiPackCommissionRejectReason reason;
  private final List<MemeEmojiImageRef> memeEmojiImageRefs;

  @Builder
  private RejectMemeEmojiFinalCommand(
      String id,
      MemeEmojiApprovalActor actor,
      MemeEmojiPackStatus fromStatus,
      MemeEmojiPackCommissionRejectReason reason,
      List<MemeEmojiImageRef> memeEmojiImageRefs) {
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.actor = ValidationAssert.requireNonNull("actor", actor);
    this.fromStatus = ValidationAssert.requireNonNull("fromStatus", fromStatus);
    this.reason = ValidationAssert.requireNonNull("reason", reason);
    this.memeEmojiImageRefs = MemeEmojiAssert.requireFinalImageRefs(memeEmojiImageRefs);
  }

  public static RejectMemeEmojiFinalCommand of(
      String id,
      MemeEmojiApprovalActor actor,
      MemeEmojiPackStatus fromStatus,
      MemeEmojiPackCommissionRejectReason reason,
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
