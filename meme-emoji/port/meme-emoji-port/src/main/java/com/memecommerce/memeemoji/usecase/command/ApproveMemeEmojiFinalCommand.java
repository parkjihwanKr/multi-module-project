package com.memecommerce.memeemoji.usecase.command;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiApprovalActor;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiStatus;
import lombok.Builder;
import lombok.Getter;

@Getter
public class ApproveMemeEmojiFinalCommand {
  private final String id;
  private final MemeEmojiApprovalActor actor;
  private final MemeEmojiStatus fromStatus;
  private final MemeEmojiStatus toStatus;

  @Builder
  private ApproveMemeEmojiFinalCommand(
      String id, MemeEmojiApprovalActor actor, MemeEmojiStatus fromStatus, MemeEmojiStatus toStatus) {
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.actor = ValidationAssert.requireNonNull("actor", actor);
    this.fromStatus = ValidationAssert.requireNonNull("fromStatus", fromStatus);
    this.toStatus = ValidationAssert.requireNonNull("toStatus", toStatus);
  }

  public static ApproveMemeEmojiFinalCommand of(
      String id, MemeEmojiApprovalActor actor, MemeEmojiStatus fromStatus, MemeEmojiStatus toStatus) {
    return ApproveMemeEmojiFinalCommand.builder()
        .id(id)
        .actor(actor)
        .fromStatus(fromStatus)
        .toStatus(toStatus)
        .build();
  }
}
