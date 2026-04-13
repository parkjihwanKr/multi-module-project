package com.memecommerce.memeemoji.usecase.command;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiApprovalActor;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiStatus;
import lombok.Builder;
import lombok.Getter;

@Getter
public class ApproveMemeEmojiDraftCommand {
  private final String id;
  private final MemeEmojiApprovalActor actor;
  private final MemeEmojiStatus fromStatus;
  private final MemeEmojiStatus toStatus;

  @Builder
  private ApproveMemeEmojiDraftCommand(
      String id, MemeEmojiApprovalActor actor, MemeEmojiStatus fromStatus, MemeEmojiStatus toStatus) {
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.actor = ValidationAssert.requireNonNull("actor", actor);
    this.fromStatus = ValidationAssert.requireNonNull("fromStatus", fromStatus);
    this.toStatus = ValidationAssert.requireNonNull("toStatus", toStatus);
  }

  public static ApproveMemeEmojiDraftCommand of(
      String id, MemeEmojiApprovalActor actor, MemeEmojiStatus fromStatus, MemeEmojiStatus toStatus) {
    return ApproveMemeEmojiDraftCommand.builder()
        .id(id)
        .actor(actor)
        .fromStatus(fromStatus)
        .toStatus(toStatus)
        .build();
  }
}
