package com.memecommerce.memeemoji.usecase.command;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiApprovalActor;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiStatus;
import lombok.Builder;
import lombok.Getter;

@Getter
public class RejectMemeEmojiDraftCommand {

  private final String id;
  private final MemeEmojiApprovalActor actor;
  private final MemeEmojiStatus fromStatus;
  private final String reason;

  @Builder
  private RejectMemeEmojiDraftCommand(
      String id, MemeEmojiApprovalActor actor, MemeEmojiStatus fromStatus, String reason) {
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.actor = ValidationAssert.requireNonNull("actor", actor);
    this.fromStatus = ValidationAssert.requireNonNull("fromStatus", fromStatus);
    this.reason = ValidationAssert.requireNonBlank("reason", reason);
  }

  public static RejectMemeEmojiDraftCommand of(
      String id, MemeEmojiApprovalActor actor, MemeEmojiStatus fromStatus, String reason) {
    return RejectMemeEmojiDraftCommand.builder()
        .id(id)
        .actor(actor)
        .fromStatus(fromStatus)
        .reason(reason)
        .build();
  }
}
