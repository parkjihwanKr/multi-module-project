package com.memecommerce.memeemoji.port.usecase.command;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiApprovalActor;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPackCancelReason;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPackStatus;
import lombok.Builder;
import lombok.Getter;

@Getter
public class RejectMemeEmojiDraftCommand {

  private final String id;
  private final MemeEmojiApprovalActor actor;
  private final MemeEmojiPackStatus fromStatus;
  private final MemeEmojiPackCancelReason reason;

  @Builder
  private RejectMemeEmojiDraftCommand(
      String id, MemeEmojiApprovalActor actor, MemeEmojiPackStatus fromStatus, MemeEmojiPackCancelReason reason) {
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.actor = ValidationAssert.requireNonNull("actor", actor);
    this.fromStatus = ValidationAssert.requireNonNull("fromStatus", fromStatus);
    this.reason = ValidationAssert.requireNonNull("reason", reason);
  }

  public static RejectMemeEmojiDraftCommand of(
      String id, MemeEmojiApprovalActor actor, MemeEmojiPackStatus fromStatus, MemeEmojiPackCancelReason reason) {
    return RejectMemeEmojiDraftCommand.builder()
        .id(id)
        .actor(actor)
        .fromStatus(fromStatus)
        .reason(reason)
        .build();
  }
}
